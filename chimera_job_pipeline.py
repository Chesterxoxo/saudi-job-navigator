#!/usr/bin/env python3
"""Fail-closed, idempotent job ingestion using Career Operations policy gates.

This module only evaluates and stores job listings. It does not submit applications,
contact employers, or require the optional CHIMERA orchestration runtime.
"""
from __future__ import annotations

import hashlib
import json
import re
import sqlite3
from pathlib import Path
from typing import Any, Mapping, Sequence

import career_ops_engine as career


class BatchConflictError(ValueError):
    """An idempotency key was reused with different data or an unfinished batch."""


def ingest_and_triage_jobs(
    career_db_path: str | Path,
    listings: Sequence[Mapping[str, Any]],
    batch_idempotency_key: str,
) -> dict[str, Any]:
    """Evaluate a batch once; persist non-rejected listings via validated upsert only."""
    if not isinstance(batch_idempotency_key, str) or not re.fullmatch(r"[A-Za-z0-9._:-]{8,128}", batch_idempotency_key):
        raise ValueError("Batch idempotency key must be 8-128 safe characters")
    if isinstance(listings, (str, bytes)) or not isinstance(listings, Sequence) or len(listings) > 500:
        raise ValueError("Listings must be a sequence containing at most 500 items")
    allowed_fields = {
        "company_name", "role_title", "location", "job_url", "job_description",
        "external_job_id", "ats_platform", "expected_salary", "published_salary_min",
        "published_salary_max", "required_years_exp",
    }
    clean_listings: list[dict[str, Any]] = []
    for index, item in enumerate(listings):
        if not isinstance(item, Mapping):
            raise ValueError(f"Listing {index} must be an object")
        if set(item) - allowed_fields:
            raise ValueError(f"Listing {index} contains unsupported fields")
        clean_listings.append(dict(item))
    payload_bytes = json.dumps(clean_listings, sort_keys=True, ensure_ascii=False, separators=(",", ":"), allow_nan=False).encode("utf-8")
    if len(payload_bytes) > 2 * 1024 * 1024:
        raise ValueError("Serialized listing batch exceeds 2 MiB")
    payload_hash = hashlib.sha256(payload_bytes).hexdigest()

    db_path = Path(career_db_path)
    conn = career.init_db(db_path)
    try:
        conn.execute("BEGIN IMMEDIATE")
        previous = conn.execute(
            "SELECT payload_sha256, status, result_json FROM ingestion_batches WHERE idempotency_key=?",
            (batch_idempotency_key,),
        ).fetchone()
        if previous:
            conn.rollback()
            if previous["payload_sha256"] != payload_hash:
                raise BatchConflictError("Batch idempotency key was already used for different listing data")
            if previous["status"] != "COMPLETE" or not previous["result_json"]:
                raise BatchConflictError("An earlier attempt with this key is unfinished; operator review is required")
            return json.loads(previous["result_json"])
        conn.execute(
            "INSERT INTO ingestion_batches(idempotency_key,payload_sha256,status,created_at) VALUES(?,?,'PROCESSING',?)",
            (batch_idempotency_key, payload_hash, career.now_utc_iso()),
        )
        conn.commit()

        counts = {"PATH_A_AUTO": 0, "PATH_B_REVIEW": 0, "REJECT": 0}
        outcomes: list[dict[str, Any]] = []
        for index, item in enumerate(clean_listings):
            company = item.get("company_name")
            role = item.get("role_title")
            location = item.get("location")
            url = item.get("job_url")
            result = career.evaluate_job_and_application(
                conn,
                company_name=company,
                role_title=role,
                location=location,
                job_description=item.get("job_description", ""),
                external_job_id=item.get("external_job_id", ""),
                ats_platform=item.get("ats_platform", ""),
                expected_salary=item.get("expected_salary"),
                published_salary_min=item.get("published_salary_min"),
                published_salary_max=item.get("published_salary_max"),
                required_years_exp=item.get("required_years_exp"),
                job_url=url,
            )
            counts[result.decision] += 1
            persisted_job_id = None
            persistence = "NOT_STORED"
            description = item.get("job_description", "")
            if (
                result.decision != "REJECT"
                and isinstance(company, str) and isinstance(role, str) and isinstance(location, str)
                and isinstance(url, str) and url.strip()
                and isinstance(description, str) and len(description) <= career.MAX_TEXT_LENGTH
            ):
                try:
                    persisted_job_id, _created = career.upsert_job(
                        conn,
                        company_name=company,
                        role_title=role,
                        location=location,
                        job_url=url,
                        external_job_id=item.get("external_job_id", ""),
                        ats_platform=item.get("ats_platform", ""),
                        published_salary_min=item.get("published_salary_min"),
                        published_salary_max=item.get("published_salary_max"),
                        requirements_summary=description,
                        fit_status="QUALIFIED" if result.decision == "PATH_A_AUTO" else "BORDERLINE",
                    )
                    persistence = "UPSERTED"
                except ValueError as error:
                    persistence = "NOT_STORED_VALIDATION_FAILED"
                    result.reasons.append(f"Listing persistence validation failed: {error}")
            outcomes.append({
                "index": index,
                "company": company if isinstance(company, str) else None,
                "role": role if isinstance(role, str) else None,
                "decision": result.decision,
                "reasons": result.reasons,
                "expected_salary_sar": result.expected_salary_sar,
                "current_salary_sar": None,
                "persistence": persistence,
                "job_id": persisted_job_id,
            })

        output = {"batch_idempotency_key": batch_idempotency_key, "counts": counts, "results": outcomes}
        result_json = json.dumps(output, ensure_ascii=False, allow_nan=False, separators=(",", ":"))
        conn.execute(
            "UPDATE ingestion_batches SET status='COMPLETE',result_json=?,completed_at=? WHERE idempotency_key=?",
            (result_json, career.now_utc_iso(), batch_idempotency_key),
        )
        conn.commit()
        return output
    except Exception:
        if conn.in_transaction:
            conn.rollback()
        raise
    finally:
        conn.close()
