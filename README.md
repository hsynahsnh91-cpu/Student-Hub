# Student Hub

تطبيق مؤقت وتركيز احترافي شامل للدراسة والعمل والمهام اليومية.  
المطور: **المهندس أبوعمر** — **TikTok: eng1aboomar**

## بناء ملف APK تلقائياً عبر GitHub Actions

تم تجهيز ملف سير العمل `.github/workflows/build-apk.yml` لبناء التطبيق وتحميل ملف `APK` مباشرةً من GitHub:

1. اضغط على زر **GitHub** في AI Studio لرفع المشروع إلى مستودعك.
2. افتح المستودع على GitHub ثم انتقل إلى تبويب **Actions**.
3. اختر **Build Student Hub APK** (يعمل تلقائياً عند كل `push`، أو يمكنك تشغيله يدوياً عبر **Run workflow**).
4. بعد اكتمال البناء، ستجد ملف التطبيق جاهزاً للتحميل تحت **Artifacts**:
   - `StudentHub-Debug-APK` (جاهز فوراً للتثبيت على الهاتف بدون أي إعدادات إضافية).

### اختياري: بناء نسخة Release موقّعة
إذا أردت بناء نسخة **Release APK** موقّعة بمفتاحك الخاص، أضف هذه المتغيرات في **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64`: محتوى ملف `.jks` محوّل إلى Base64.
- `STORE_PASSWORD`: كلمة مرور Keystore.
- `KEY_PASSWORD`: كلمة مرور المفتاح (`keyAlias = "upload"`).

عند توفر هذه الأسرار سيبني GitHub تلقائياً ويرفع `StudentHub-Release-APK` أيضاً.
