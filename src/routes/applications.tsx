import { createFileRoute, Link } from "@tanstack/react-router";
import { useState } from "react";
import { PROFILE, coverLetter, gmailLink, mailtoLink, outlookLink, whatsappLink } from "@/lib/jobs";
import { STATUS_LABEL, useApplications, type Application, type Status } from "@/lib/store";

export const Route = createFileRoute("/applications")({
  head: () => ({
    meta: [
      { title: "طلباتي — وظيفتي" },
      { name: "description", content: "تابع طلبات التوظيف وتواصل مع الشركات عبر Gmail وواتساب." },
      { property: "og:title", content: "طلباتي — وظيفتي" },
      { property: "og:description", content: "متابعة الطلبات والتواصل مع أصحاب العمل." },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary" },
    ],
  }),
  component: Applications,
});

const STATUSES = Object.keys(STATUS_LABEL) as Status[];

function Applications() {
  const { apps, add, update, remove } = useApplications();
  const [filter, setFilter] = useState<Status | "all">("all");
  const [form, setForm] = useState({ company: "", role: "Sales Specialist", email: "", phone: "", url: "" });
  const [showForm, setShowForm] = useState(false);
  const list = filter === "all" ? apps : apps.filter((a) => a.status === filter);

  return (
    <main className="px-5 pt-6">
      <h1 className="text-2xl font-bold text-primary">طلباتي</h1>
      <div className="mt-3 grid grid-cols-3 gap-2 text-center">
        {(["applied", "interview", "offer"] as Status[]).map((st) => (
          <div key={st} className="rounded-2xl bg-card p-3 border"><p className="text-2xl font-bold text-primary">{apps.filter((a) => a.status === st).length}</p><p className="text-xs text-muted-foreground">{STATUS_LABEL[st]}</p></div>
        ))}
      </div>

      <button onClick={() => setShowForm(!showForm)} className="mt-4 w-full rounded-2xl bg-accent py-3 font-semibold text-accent-foreground">+ أضف وظيفة وجدتها (شركة / إيميل / رقم)</button>
      {showForm && (
        <form className="mt-3 space-y-2 rounded-2xl border bg-card p-4" onSubmit={(e) => {
          e.preventDefault();
          if (!form.company.trim()) return;
          add({ ...form, company: form.company.trim().slice(0, 100), source: "يدوي", status: "applied", notes: "" });
          setForm({ company: "", role: form.role, email: "", phone: "", url: "" }); setShowForm(false);
        }}>
          {([["company", "اسم الشركة *"], ["role", "المسمى الوظيفي"], ["email", "إيميل التوظيف"], ["phone", "رقم واتساب / هاتف"], ["url", "رابط الإعلان"]] as const).map(([k, l]) => (
            <input key={k} aria-label={l} placeholder={l} value={form[k]} maxLength={200} onChange={(e) => setForm({ ...form, [k]: e.target.value })}
              type={k === "email" ? "email" : "text"} className="w-full rounded-xl border bg-background px-3 py-2.5 text-sm" />
          ))}
          <button className="w-full rounded-xl bg-primary py-2.5 text-primary-foreground">حفظ</button>
        </form>
      )}

      <div className="mt-4 flex gap-2 overflow-x-auto pb-1 text-sm">
        {(["all", ...STATUSES] as const).map((st) => (
          <button key={st} onClick={() => setFilter(st)} className={`shrink-0 rounded-full border px-3 py-1 ${filter === st ? "bg-primary text-primary-foreground" : "bg-card"}`}>{st === "all" ? "الكل" : STATUS_LABEL[st]}</button>
        ))}
      </div>

      {list.length === 0 ? (
        <div className="mt-8 rounded-2xl border border-dashed p-8 text-center">
          <p className="font-semibold">لا توجد طلبات بعد</p>
          <p className="mt-1 text-sm text-muted-foreground">كل بحث تفتحه يظهر هنا تلقائيًا.</p>
          <Link to="/" className="mt-3 inline-block rounded-xl bg-primary px-4 py-2 text-primary-foreground">ابدأ البحث</Link>
        </div>
      ) : (
        <ul className="mt-3 space-y-3">{list.map((a) => <Card key={a.id} a={a} update={update} remove={remove} />)}</ul>
      )}
    </main>
  );
}

function Card({ a, update, remove }: { a: Application; update: (id: string, p: Partial<Application>) => void; remove: (id: string) => void }) {
  const [open, setOpen] = useState(false);
  const subject = `Application – ${a.role} – ${PROFILE.name}`;
  const body = coverLetter(a.role, a.company || undefined);
  const follow = `Dear Hiring Team,\n\nI applied for the ${a.role} role${a.company ? ` at ${a.company}` : ""} and wanted to follow up on my application. I remain very interested and available for a call.\n\nBest regards,\n${PROFILE.name}\n${PROFILE.phone}`;
  const contacted = () => a.status === "applied" || a.status === "opened" ? update(a.id, { status: "contacted" }) : undefined;
  return (
    <li className="rounded-2xl border bg-card p-4">
      <div className="grid grid-cols-[minmax(0,1fr)_auto] gap-2">
        <div className="min-w-0">
          <p className="truncate font-semibold" dir="auto">{a.company || a.role}</p>
          <p className="truncate text-xs text-muted-foreground" dir="auto">{a.company ? a.role + " · " : ""}{a.source} · {new Date(a.createdAt).toLocaleDateString("ar-SA")}</p>
        </div>
        <select aria-label="الحالة" value={a.status} onChange={(e) => update(a.id, { status: e.target.value as Status })} className="shrink-0 rounded-lg border bg-secondary px-2 py-1 text-xs">
          {STATUSES.map((s) => <option key={s} value={s}>{STATUS_LABEL[s]}</option>)}
        </select>
      </div>
      <div className="mt-3 flex flex-wrap gap-2 text-sm">
        {a.url && <a href={a.url} target="_blank" rel="noreferrer" className="rounded-xl bg-primary px-3 py-1.5 text-primary-foreground">فتح الإعلان</a>}
        <button onClick={() => setOpen(!open)} className="rounded-xl border px-3 py-1.5">تواصل</button>
        <button onClick={() => remove(a.id)} className="rounded-xl px-3 py-1.5 text-destructive">حذف</button>
      </div>
      {open && (
        <div className="mt-3 space-y-2 rounded-xl bg-muted p-3">
          <input aria-label="إيميل الشركة" placeholder="إيميل الشركة" defaultValue={a.email} onBlur={(e) => update(a.id, { email: e.target.value.trim() })} className="w-full rounded-lg border bg-card px-3 py-2 text-sm" />
          <input aria-label="رقم الشركة" placeholder="رقم واتساب الشركة" defaultValue={a.phone} onBlur={(e) => update(a.id, { phone: e.target.value.trim() })} className="w-full rounded-lg border bg-card px-3 py-2 text-sm" />
          <div className="grid grid-cols-2 gap-2 text-sm">
            <a onClick={contacted} href={gmailLink(a.email, subject, body)} target="_blank" rel="noreferrer" className="rounded-lg bg-card py-2 text-center">Gmail: تقديم</a>
            <a onClick={contacted} href={gmailLink(a.email, `Follow-up – ${subject}`, follow)} target="_blank" rel="noreferrer" className="rounded-lg bg-card py-2 text-center">Gmail: متابعة</a>
            <a onClick={contacted} href={outlookLink(a.email, subject, body)} target="_blank" rel="noreferrer" className="rounded-lg bg-card py-2 text-center">Outlook</a>
            <a onClick={contacted} href={mailtoLink(a.email, subject, body)} className="rounded-lg bg-card py-2 text-center">تطبيق البريد</a>
            {a.phone && <a onClick={contacted} href={whatsappLink(a.phone, follow)} target="_blank" rel="noreferrer" className="rounded-lg bg-card py-2 text-center">واتساب</a>}
            {a.phone && <a href={`tel:${a.phone}`} className="rounded-lg bg-card py-2 text-center">اتصال</a>}
            <a href={`https://www.linkedin.com/search/results/people/?keywords=${encodeURIComponent(`${a.company} recruiter`)}`} target="_blank" rel="noreferrer" className="col-span-2 rounded-lg bg-card py-2 text-center">ابحث عن مسؤول التوظيف في LinkedIn</a>
          </div>
          <p className="text-xs text-muted-foreground">لا تنسَ إرفاق سيرتك الذاتية في Gmail قبل الإرسال.</p>
        </div>
      )}
    </li>
  );
}
