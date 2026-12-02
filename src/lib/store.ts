import { useEffect, useState } from "react";

export type Status = "opened" | "applied" | "contacted" | "interview" | "offer" | "rejected";
export const STATUS_LABEL: Record<Status, string> = {
  opened: "تم فتح البحث", applied: "تم التقديم", contacted: "تم التواصل", interview: "مقابلة", offer: "عرض وظيفي", rejected: "مرفوض",
};
export type Application = {
  id: string; role: string; source: string; company: string; url: string; email: string; phone: string;
  status: Status; createdAt: number; notes: string;
};

const KEY = "ksa-job-apply.applications";
const read = (): Application[] => {
  try { return JSON.parse(localStorage.getItem(KEY) ?? "[]") as Application[]; } catch { return []; }
};

export function useApplications() {
  const [apps, setApps] = useState<Application[]>([]);
  useEffect(() => {
    setApps(read());
    const on = () => setApps(read());
    window.addEventListener("apps-changed", on);
    return () => window.removeEventListener("apps-changed", on);
  }, []);
  const save = (next: Application[]) => {
    localStorage.setItem(KEY, JSON.stringify(next));
    window.dispatchEvent(new Event("apps-changed"));
  };
  return {
    apps,
    add: (a: Omit<Application, "id" | "createdAt">) =>
      save([{ ...a, id: String(Date.now()) + Math.floor(Math.random() * 1000), createdAt: Date.now() }, ...read()]),
    update: (id: string, patch: Partial<Application>) => save(read().map((x) => (x.id === id ? { ...x, ...patch } : x))),
    remove: (id: string) => save(read().filter((x) => x.id !== id)),
  };
}
