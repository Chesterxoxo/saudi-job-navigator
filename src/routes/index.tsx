import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { CITIES, ROLES, SOURCES, SUGGESTED_ROLES } from "@/lib/jobs";
import { cn } from "@/lib/utils";

export const Route = createFileRoute("/")({
  head: () => ({
    meta: [
      { title: "أين تريد البحث؟ — وظيفتي" },
      { name: "description", content: "اختر المواقع والوظائف وابدأ البحث والتقديم في كل السعودية." },
      { property: "og:title", content: "وظيفتي — بحث وتقديم في السعودية" },
      { property: "og:description", content: "Indeed وLinkedIn وBayt وNaukri وGoogle في مكان واحد." },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary" },
    ],
  }),
  component: Start,
});

const chip = (on: boolean) =>
  cn("rounded-full border px-3 py-1.5 text-sm transition-colors", on ? "border-primary bg-primary text-primary-foreground" : "bg-card text-foreground");

function Start() {
  const navigate = useNavigate();
  const [sources, setSources] = useState<string[]>(SOURCES.map((s) => s.id));
  const [roles, setRoles] = useState<string[]>(["Sales Specialist", "Business Development Executive"]);
  const [extraRoles, setExtraRoles] = useState<string[]>([]);
  const [adding, setAdding] = useState(false);
  const [newRole, setNewRole] = useState("");
  const [city, setCity] = useState("all");
  const all = sources.length === SOURCES.length;
  const toggle = (list: string[], set: (v: string[]) => void, v: string) => set(list.includes(v) ? list.filter((x) => x !== v) : [...list, v]);

  const addRole = () => {
    const r = newRole.trim();
    if (r && !ROLES.includes(r) && !extraRoles.includes(r)) setExtraRoles([...extraRoles, r]);
    if (r && !roles.includes(r)) setRoles([...roles, r]);
    setNewRole(""); setAdding(false);
  };

  return (
    <main className="px-5 pt-8">
      <p className="text-sm font-medium text-accent-foreground/80">أحمد، جاهز نبدأ؟</p>
      <h1 className="mt-1 text-3xl font-bold text-primary">أين تريد البحث؟</h1>

      <section className="mt-7">
        <h2 className="mb-3 text-sm font-semibold text-muted-foreground">المصادر</h2>
        <div className="grid grid-cols-3 gap-2.5">
          {SOURCES.map((s) => {
            const on = sources.includes(s.id);
            return (
              <button key={s.id} type="button" aria-pressed={on} onClick={() => toggle(sources, setSources, s.id)}
                className={cn("flex h-16 items-center justify-center rounded-2xl border-2 text-sm font-semibold", on ? "border-primary bg-secondary text-primary" : "border-border bg-card text-muted-foreground")}>
                <span dir="ltr">{s.name}</span>
              </button>
            );
          })}
        </div>
        <button type="button" aria-pressed={all} onClick={() => setSources(all ? [] : SOURCES.map((s) => s.id))}
          className={cn("mt-2.5 w-full rounded-2xl border-2 py-3 text-sm font-semibold", all ? "border-accent bg-accent text-accent-foreground" : "border-border bg-card")}>
          كل المواقع {all && "✓"}
        </button>
      </section>

      <section className="mt-7">
        <h2 className="mb-3 text-sm font-semibold text-muted-foreground">الوظيفة</h2>
        <div className="flex flex-wrap gap-2" dir="ltr">
          {[...ROLES, ...extraRoles].map((r) => (
            <button key={r} type="button" aria-pressed={roles.includes(r)} onClick={() => toggle(roles, setRoles, r)} className={chip(roles.includes(r))}>{r}</button>
          ))}
          {adding ? (
            <form onSubmit={(e) => { e.preventDefault(); addRole(); }} className="flex gap-1">
              <input autoFocus value={newRole} onChange={(e) => setNewRole(e.target.value)} maxLength={60} placeholder="Job title" aria-label="وظيفة جديدة"
                className="w-40 rounded-full border bg-card px-3 py-1.5 text-sm outline-hidden focus:border-primary" />
              <button className="rounded-full bg-primary px-3 text-sm text-primary-foreground">إضافة</button>
            </form>
          ) : (
            <button type="button" onClick={() => setAdding(true)} className="rounded-full border border-dashed border-primary px-3 py-1.5 text-sm text-primary">+ إضافة</button>
          )}
        </div>
        <p className="mt-3 text-xs text-muted-foreground">مقترحة من سيرتك:</p>
        <div className="mt-1.5 flex flex-wrap gap-2" dir="ltr">
          {SUGGESTED_ROLES.map((r) => (
            <button key={r} type="button" aria-pressed={roles.includes(r)} onClick={() => toggle(roles, setRoles, r)} className={cn(chip(roles.includes(r)), "border-dashed")}>{r}</button>
          ))}
        </div>
      </section>

      <section className="mt-7">
        <h2 className="mb-3 text-sm font-semibold text-muted-foreground">الموقع</h2>
        <select value={city} onChange={(e) => setCity(e.target.value)} aria-label="الموقع"
          className="w-full rounded-2xl border-2 bg-card px-4 py-3.5 text-base font-medium">
          {CITIES.map((c) => <option key={c.id} value={c.id}>📍 {c.name}</option>)}
        </select>
      </section>

      <div className="sticky bottom-16 mt-8 bg-linear-to-t from-background via-background pt-3 pb-3">
        <button type="button" disabled={!sources.length || !roles.length}
          onClick={() => navigate({ to: "/results", search: { s: sources.join(","), r: roles.join("|"), c: city } })}
          className="w-full rounded-2xl bg-primary py-4 text-lg font-bold text-primary-foreground shadow-lg disabled:opacity-40">
          ابدأ البحث والتقديم
        </button>
        {(!sources.length || !roles.length) && <p className="mt-2 text-center text-xs text-destructive">اختر مصدرًا ووظيفة واحدة على الأقل</p>}
        <p className="mt-2 text-center text-xs text-muted-foreground">{sources.length} مصادر × {roles.length} وظائف = {sources.length * roles.length} بحث</p>
      </div>
    </main>
  );
}
