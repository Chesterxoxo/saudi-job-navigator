import { createFileRoute, Link } from "@tanstack/react-router";
import { useState } from "react";
import { ALL_SOURCES, EXTRA_SOURCES, PROFILE, SOURCES, cityName, coverLetter, gmailLink, type Source } from "@/lib/jobs";
import { useApplications } from "@/lib/store";
import { cn } from "@/lib/utils";

export const Route = createFileRoute("/results")({
  validateSearch: (s: Record<string, unknown>) => ({
    s: typeof s["s"] === "string" ? s["s"] : SOURCES.map((x) => x.id).join(","),
    r: typeof s["r"] === "string" ? s["r"] : "Sales Specialist",
    c: typeof s["c"] === "string" ? s["c"] : "all",
  }),
  head: () => ({
    meta: [
      { title: "نتائج البحث والتقديم — وظيفتي" },
      { name: "description", content: "كل عمليات البحث جاهزة مع رسالة التقديم والتواصل." },
      { property: "og:title", content: "نتائج البحث — وظيفتي" },
      { property: "og:description", content: "افتح النتائج وقدّم وتواصل من مكان واحد." },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary" },
    ],
  }),
  component: Results,
});

type Task = { key: string; source: Source; role: string; url: string };

function Results() {
  const { s, r, c } = Route.useSearch();
  const roles = r.split("|").filter(Boolean);
  const chosen = SOURCES.filter((x) => s.split(",").includes(x.id));
  const tasks: Task[] = roles.flatMap((role) => chosen.map((source) => ({ key: `${source.id}-${role}`, source, role, url: source.url(role, c) })));
  const { apps, add } = useApplications();
  const [done, setDone] = useState<string[]>([]);
  const [copied, setCopied] = useState(false);
  const [extra, setExtra] = useState(false);
  const next = tasks.find((t) => !done.includes(t.key));
  const progress = tasks.length ? Math.round((done.length / tasks.length) * 100) : 0;

  const open = (t: Task) => {
    window.open(t.url, "_blank", "noopener");
    setDone((d) => (d.includes(t.key) ? d : [...d, t.key]));
    if (!apps.some((a) => a.url === t.url)) add({ role: t.role, source: t.source.name, company: "", url: t.url, email: "", phone: "", status: "opened", notes: "" });
  };
  const copyLetter = async (role: string) => {
    await navigator.clipboard.writeText(coverLetter(role));
    setCopied(true); setTimeout(() => setCopied(false), 1800);
  };

  return (
    <main className="px-5 pt-6">
      <Link to="/" className="text-sm text-primary">→ تعديل البحث</Link>
      <h1 className="mt-2 text-2xl font-bold text-primary">جاهز للتقديم</h1>
      <p className="text-sm text-muted-foreground">{tasks.length} بحث في 📍 {cityName(c)}</p>

      {tasks.length === 0 ? (
        <div className="mt-10 rounded-2xl border border-dashed p-8 text-center">
          <p className="font-semibold">لا يوجد بحث مختار</p>
          <Link to="/" className="mt-3 inline-block rounded-xl bg-primary px-4 py-2 text-primary-foreground">اختر المصادر والوظائف</Link>
        </div>
      ) : (
        <section className="mt-5 rounded-3xl bg-primary p-5 text-primary-foreground">
          <div className="flex items-center justify-between text-sm"><span>التقدم</span><span>{done.length}/{tasks.length}</span></div>
          <div className="mt-2 h-2 overflow-hidden rounded-full bg-primary-foreground/20"><div className="h-full bg-accent transition-all" style={{ width: `${progress}%` }} /></div>
          {next ? (
            <>
              <p className="mt-4 text-sm opacity-80">التالي:</p>
              <p className="font-bold" dir="ltr">{next.role} · {next.source.name}</p>
              <button onClick={() => open(next)} className="mt-3 w-full rounded-2xl bg-accent py-3.5 text-base font-bold text-accent-foreground">افتح وقدّم ←</button>
              <p className="mt-2 text-xs opacity-75">اضغط مرة لكل موقع — المتصفح يمنع فتح كل التبويبات دفعة واحدة. كل بحث يُحفظ تلقائيًا في «طلباتي».</p>
            </>
          ) : (
            <div className="mt-4">
              <p className="font-bold">انتهيت من كل عمليات البحث 🎉</p>
              <Link to="/applications" className="mt-3 block rounded-2xl bg-accent py-3 text-center font-bold text-accent-foreground">تابع طلباتك وتواصل مع الشركات</Link>
            </div>
          )}
        </section>
      )}

      {tasks.length > 0 && (
        <section className="mt-5 rounded-2xl border bg-card p-4">
          <h2 className="font-semibold">عدّة التقديم السريع</h2>
          <p className="mt-1 text-xs text-muted-foreground">انسخ الرسالة والصقها في خانة التقديم أو أرسلها بالإيميل.</p>
          <div className="mt-3 grid grid-cols-2 gap-2 text-sm">
            <button onClick={() => copyLetter(roles[0] ?? "Sales")} className="rounded-xl bg-secondary py-2.5 font-medium text-secondary-foreground">{copied ? "تم النسخ ✓" : "نسخ رسالة التقديم"}</button>
            <a href={gmailLink("", `Application – ${roles[0] ?? "Sales"} – ${PROFILE.name}`, coverLetter(roles[0] ?? "Sales"))} target="_blank" rel="noreferrer" className="rounded-xl bg-secondary py-2.5 text-center font-medium text-secondary-foreground">إرسال عبر Gmail</a>
          </div>
        </section>
      )}

      <section className="mt-6 space-y-5">
        {roles.map((role) => (
          <div key={role}>
            <h3 className="mb-2 font-semibold" dir="ltr">{role}</h3>
            <ul className="space-y-2">
              {chosen.map((source) => {
                const t = tasks.find((x) => x.key === `${source.id}-${role}`)!;
                const isDone = done.includes(t.key);
                return (
                  <li key={t.key} className={cn("grid grid-cols-[minmax(0,1fr)_auto] items-center gap-3 rounded-2xl border bg-card p-3", isDone && "opacity-60")}>
                    <div className="min-w-0"><p className="font-medium">{source.name} {isDone && "✓"}</p><p className="truncate text-xs text-muted-foreground">{source.note}</p></div>
                    <button onClick={() => open(t)} className="shrink-0 rounded-xl bg-primary px-4 py-2 text-sm text-primary-foreground">{isDone ? "افتح مجددًا" : "افتح"}</button>
                  </li>
                );
              })}
            </ul>
          </div>
        ))}
      </section>

      <section className="mt-8 rounded-2xl border-2 border-dashed border-accent p-4">
        <button onClick={() => setExtra(!extra)} className="w-full text-start font-semibold">مواقع إضافية مقترحة لكل السعودية {extra ? "▲" : "▼"}</button>
        {extra && (
          <ul className="mt-3 space-y-2">
            {roles.flatMap((role) => EXTRA_SOURCES.map((src) => ({ role, src }))).map(({ role, src }) => (
              <li key={src.id + role} className="grid grid-cols-[minmax(0,1fr)_auto] items-center gap-3">
                <div className="min-w-0"><p className="text-sm font-medium">{src.name} · <span dir="ltr">{role}</span></p><p className="truncate text-xs text-muted-foreground">{src.note}</p></div>
                <button onClick={() => open({ key: `${src.id}-${role}`, source: src, role, url: src.url(role, c) })} className="shrink-0 rounded-xl border px-3 py-1.5 text-sm">افتح</button>
              </li>
            ))}
          </ul>
        )}
      </section>
      <p className="mt-4 text-center text-xs text-muted-foreground">{ALL_SOURCES.length} مصدرًا متاحًا</p>
    </main>
  );
}
