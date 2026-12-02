import { createFileRoute } from "@tanstack/react-router";
import { useState } from "react";
import { PROFILE, coverLetter } from "@/lib/jobs";

export const Route = createFileRoute("/profile")({
  head: () => ({
    meta: [
      { title: "ملفي والرسائل — وظيفتي" },
      { name: "description", content: "بياناتك ورسائل التقديم الجاهزة ونصائح للتقديم في السعودية." },
      { property: "og:title", content: "ملفي والرسائل — وظيفتي" },
      { property: "og:description", content: "رسائل تقديم جاهزة ونصائح." },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary" },
    ],
  }),
  component: Profile,
});

const TIPS = [
  "قدّم في أول 48 ساعة من نشر الإعلان — فرص الرد أعلى بكثير.",
  "في LinkedIn فعّل «Open to Work» وتنبيهات الوظائف لكل مسمى.",
  "أرسل رسالة قصيرة لمسؤول التوظيف بعد التقديم مباشرة.",
  "تابع بعد 5–7 أيام إن لم يصلك رد — زر «Gmail: متابعة» في طلباتي.",
  "اذكر أرقامك: 110–125% من التارجت، Top 5% في stc.",
  "سجّل في جدارات — كثير من الشركات تشترطه.",
];

function Profile() {
  const [role, setRole] = useState("Sales Specialist");
  const [copied, setCopied] = useState("");
  const copy = async (k: string, t: string) => { await navigator.clipboard.writeText(t); setCopied(k); setTimeout(() => setCopied(""), 1500); };
  const fields: [string, string][] = [["الاسم", PROFILE.name], ["الجوال", PROFILE.phone], ["الإيميل", PROFILE.email], ["LinkedIn", PROFILE.linkedin], ["المدينة", PROFILE.city]];
  return (
    <main className="px-5 pt-6">
      <h1 className="text-2xl font-bold text-primary">ملفي والرسائل</h1>
      <section className="mt-4 rounded-2xl border bg-card p-4">
        <h2 className="font-semibold">بيانات التقديم — اضغط للنسخ</h2>
        <ul className="mt-2 divide-y">
          {fields.map(([l, v]) => (
            <li key={l}><button onClick={() => copy(l, v)} className="grid w-full grid-cols-[auto_minmax(0,1fr)_auto] gap-3 py-2.5 text-start text-sm">
              <span className="text-muted-foreground">{l}</span><span className="truncate" dir="ltr">{v}</span><span className="text-primary">{copied === l ? "✓" : "نسخ"}</span>
            </button></li>
          ))}
        </ul>
      </section>
      <section className="mt-4 rounded-2xl border bg-card p-4">
        <h2 className="font-semibold">رسالة التقديم</h2>
        <input aria-label="المسمى" value={role} onChange={(e) => setRole(e.target.value)} dir="ltr" className="mt-2 w-full rounded-xl border bg-background px-3 py-2 text-sm" />
        <pre dir="ltr" className="mt-2 max-h-64 overflow-auto whitespace-pre-wrap rounded-xl bg-muted p-3 font-sans text-xs">{coverLetter(role)}</pre>
        <button onClick={() => copy("letter", coverLetter(role))} className="mt-2 w-full rounded-xl bg-primary py-2.5 text-primary-foreground">{copied === "letter" ? "تم النسخ ✓" : "نسخ الرسالة"}</button>
      </section>
      <section className="mt-4 rounded-2xl bg-secondary p-4">
        <h2 className="font-semibold text-secondary-foreground">اقتراحات لك</h2>
        <ul className="mt-2 list-disc space-y-1.5 ps-5 text-sm">{TIPS.map((t) => <li key={t}>{t}</li>)}</ul>
      </section>
    </main>
  );
}
