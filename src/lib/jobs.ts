export type Source = { id: string; name: string; note: string; url: (role: string, city: string) => string };
const slug = (s: string) => s.toLowerCase().trim().replace(/\s+/g, "-");
const enc = encodeURIComponent;
const loc = (city: string) => (city === "all" ? "Saudi Arabia" : `${city}, Saudi Arabia`);

export const SOURCES: Source[] = [
  { id: "indeed", name: "Indeed", note: "التقديم السريع متاح في كثير من الإعلانات", url: (r, c) => `https://sa.indeed.com/jobs?q=${enc(r)}&l=${enc(c === "all" ? "" : c)}&sort=date` },
  { id: "linkedin", name: "LinkedIn", note: "مفلتر على Easy Apply — آخر أسبوع", url: (r, c) => `https://www.linkedin.com/jobs/search/?keywords=${enc(r)}&location=${enc(loc(c))}&f_AL=true&f_TPR=r604800` },
  { id: "bayt", name: "Bayt", note: "أكبر موقع وظائف خليجي", url: (r) => `https://www.bayt.com/en/saudi-arabia/jobs/${slug(r)}-jobs/` },
  { id: "naukri", name: "Naukri", note: "وظائف السعودية على Naukri", url: (r) => `https://www.naukri.com/${slug(r)}-jobs-in-saudi-arabia` },
  { id: "naukrigulf", name: "Naukri Gulf", note: "وظائف الخليج", url: (r) => `https://www.naukrigulf.com/${slug(r)}-jobs-in-saudi-arabia` },
  { id: "google", name: "Google", note: "بحث Google للوظائف من كل المواقع", url: (r, c) => `https://www.google.com/search?q=${enc(`${r} jobs ${loc(c)}`)}&ibp=htl;jobs` },
];

export const EXTRA_SOURCES: Source[] = [
  { id: "gulftalent", name: "GulfTalent", note: "وظائف شركات كبرى", url: (r) => `https://www.gulftalent.com/saudi-arabia/jobs/title/${slug(r)}` },
  { id: "tanqeeb", name: "تنقيب", note: "يجمع إعلانات من مواقع كثيرة", url: (r) => `https://saudi.tanqeeb.com/en/jobs/search?keywords=${enc(r)}` },
  { id: "glassdoor", name: "Glassdoor", note: "عبر Google", url: (r, c) => `https://www.google.com/search?q=${enc(`site:glassdoor.com ${r} ${loc(c)}`)}` },
  { id: "jadarat", name: "جدارات", note: "المنصة الوطنية للتوظيف", url: () => `https://jadarat.sa/` },
  { id: "emails", name: "إعلانات فيها إيميل", note: "Google: إعلانات تطلب إرسال السيرة بالإيميل", url: (r, c) => `https://www.google.com/search?q=${enc(`"${r}" "${loc(c)}" "send your CV" "@gmail.com" OR "@"`)}&tbs=qdr:w` },
];

export const ALL_SOURCES = [...SOURCES, ...EXTRA_SOURCES];

export const ROLES = ["Sales Specialist", "Sales Consultant", "Sales Executive", "Salesman", "Business Development Executive", "Business Development Specialist", "Business Development Consultant"];
export const SUGGESTED_ROLES = ["Key Account Manager", "Business Development Manager", "Account Executive", "Partnerships Manager", "B2B Sales Manager"];

export const CITIES = [
  { id: "all", name: "كل المملكة العربية السعودية" }, { id: "Riyadh", name: "الرياض" }, { id: "Jeddah", name: "جدة" },
  { id: "Dammam", name: "الدمام" }, { id: "Khobar", name: "الخبر" }, { id: "Makkah", name: "مكة" },
  { id: "Madinah", name: "المدينة" }, { id: "Taif", name: "الطائف" }, { id: "Tabuk", name: "تبوك" }, { id: "Abha", name: "أبها" },
];
export const cityName = (id: string) => CITIES.find((c) => c.id === id)?.name ?? id;

export const PROFILE = {
  name: "Ahmed Hussein",
  phone: "+966533808166",
  email: "ahmedchester40@gmail.com",
  linkedin: "https://linkedin.com/in/ahmed-hussein-962829448",
  city: "Jeddah",
};

export function coverLetter(role: string, company?: string) {
  const to = company ? `the ${company} hiring team` : "Hiring Manager";
  return `Dear ${to},

I am applying for the ${role} position${company ? ` at ${company}` : ""}. I am a B2B Sales and Business Development professional with 7+ years of experience in Saudi Arabia and Egypt, currently a Key Account Manager in Jeddah.

Highlights:
• Delivered 110–125% of monthly revenue targets at noon Food
• Onboarded 55+ restaurant-chain branches across Western Saudi Arabia
• Top 5% of nationwide stc sales achievers in 2023
• Increased lead-to-close conversion by 22% and cut deal-closing time by 30%

I am based in Jeddah and open to opportunities across KSA. My CV is attached. I would welcome a short call at your convenience.

Best regards,
${PROFILE.name}
${PROFILE.phone} | ${PROFILE.email}
${PROFILE.linkedin}`;
}

export const gmailLink = (to: string, subject: string, body: string) =>
  `https://mail.google.com/mail/?view=cm&fs=1&to=${enc(to)}&su=${enc(subject)}&body=${enc(body)}`;
export const mailtoLink = (to: string, subject: string, body: string) => `mailto:${to}?subject=${enc(subject)}&body=${enc(body)}`;
export const whatsappLink = (phone: string, text: string) => `https://wa.me/${phone.replace(/\D/g, "")}?text=${enc(text)}`;
export const outlookLink = (to: string, subject: string, body: string) =>
  `https://outlook.office.com/mail/deeplink/compose?to=${enc(to)}&subject=${enc(subject)}&body=${enc(body)}`;
