<p align="center">
  <img src="docs/icon.png" width="112" alt="PDF to TXT batch converter ऐप आइकन">
</p>

<h1 align="center">PDF to TXT batch converter</h1>

<p align="center">
  <b>PDF फ़ाइलों का टेक्स्ट TXT फ़ाइलों में निकालें – ऑफ़लाइन, एक साथ कई।</b><br>
  ऑफ़लाइन · बैच · बैकग्राउंड · 11 भाषाएँ
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="No internet permission" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <b>हिन्दी</b>
</p>

---

**PDF → TXT** एक Android ऐप है जो PDF फ़ाइलों में मौजूद टेक्स्ट निकालकर उसे UTF-8 `.txt` फ़ाइलों के रूप में सहेजता है – एक फ़ाइल, कई फ़ाइलें या पूरा फ़ोल्डर (सबफ़ोल्डरों सहित) एक साथ। सब कुछ डिवाइस पर ही होता है: ऐप को इंटरनेट की अनुमति नहीं है।

**डाउनलोड:** APK [रिलीज़ पेज](../../releases/latest) पर है। Android 7.0 या नया आवश्यक है।

## स्क्रीनशॉट

| मुख्य स्क्रीन | रूपांतरण जारी | सेटिंग्स |
|---|---|---|
| <img src="docs/screenshots/hi/1-main.png" width="260" alt="मुख्य स्क्रीन"> | <img src="docs/screenshots/hi/2-progress.png" width="260" alt="रूपांतरण जारी"> | <img src="docs/screenshots/hi/3-settings.png" width="260" alt="सेटिंग्स"> |

## सुविधाएँ

- PDF फ़ाइलें या इनपुट फ़ोल्डर (सबफ़ोल्डरों सहित) और आउटपुट फ़ोल्डर चुनें।
- मौजूदा फ़ाइलें कभी ओवरराइट नहीं होतीं: `Report.txt` बन जाती है `Report (2).txt`।
- **प्रगति पट्टी** प्रतिशत, बीता समय और अनुमानित शेष समय दिखाती है; बड़ी PDF में प्रगति पृष्ठ-दर-पृष्ठ बढ़ती है।
- **बैकग्राउंड में काम**: एक सूचना प्रगति और शेष समय दिखाती है और उसमें रद्द करने का बटन होता है। Android 15+ पर सिस्टम इसे दिन में अधिकतम 6 घंटे की अनुमति देता है; सीमा पूरी होने पर काम संदेश के साथ ठीक से रुक जाता है।
- **रद्द करें** दो पृष्ठों के बीच रुकता है; **रीसेट** सभी इनपुट और परिणाम साफ़ करता है; **बाहर निकलें** ऐप बंद करता है।
- **11 इंटरफ़ेस भाषाएँ**: अंग्रेज़ी, जर्मन, मंदारिन चीनी, हिन्दी, स्पेनिश, फ़्रेंच, अरबी (दाएँ से बाएँ), बांग्ला, पुर्तगाली, रूसी और उर्दू। भाषा पहली बार शुरू करने पर चुनी जाती है और सेटिंग्स में बदली जा सकती है।
- **डिबग लॉग** `.txt` फ़ाइल के रूप में (मेनू ⋮ → डिबग लॉग): देखें, साझा करें, सहेजें या हटाएँ।

केवल छवि वाले स्कैन में टेक्स्ट नहीं होता; उनके लिए OCR चाहिए और ऐप यह बताता है। पासवर्ड से सुरक्षित PDF बिना पासवर्ड के नहीं पढ़ी जा सकतीं।

## गोपनीयता

- इंटरनेट की अनुमति नहीं, कोई आँकड़े नहीं, कोई विज्ञापन नहीं, कोई खाता नहीं।
- फ़ाइलें Android के फ़ाइल पिकर (Storage Access Framework) से खोली जाती हैं; ऐप पूरे स्टोरेज की पहुँच नहीं माँगता।
- डिबग लॉग ऐप के निजी स्टोरेज में रहता है और तभी डिवाइस से बाहर जाता है जब आप उसे साझा करें या सहेजें। ऐप बैकअप बंद हैं।

## डिबग लॉग

लॉग त्रुटियाँ खोजने में मदद करता है। इंस्टॉलेशन के बाद पहले 24 घंटों तक यह अपने-आप लिखा जाता है, उसके बाद केवल हर बार ऐप शुरू होने के बाद पहले मिनट में। **सेटिंग्स → डिबग लॉग** में आप

- लॉगिंग तुरंत चालू कर सकते हैं (ऐप बंद होने तक),
- हर शुरुआत के बाद के मिनट तय कर सकते हैं या हमेशा लॉग कर सकते हैं,
- लॉग खोलकर देख, साझा कर, सहेज या हटा सकते हैं।

## अनुमतियाँ

| अनुमति | किसलिए |
|---|---|
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | ऐप बैकग्राउंड में होने पर भी रूपांतरण जारी रखना |
| `POST_NOTIFICATIONS` | सूचना में प्रगति और रद्द करने का बटन दिखाना (वैकल्पिक) |
| `WAKE_LOCK` | रूपांतरण के दौरान प्रोसेसर को जगाए रखना |

## डाउनलोड की जाँच

रिलीज़ पेज पर `SHA256SUMS.txt` में APK का SHA-256 चेकसम है। APK इस प्रमाणपत्र से साइन की गई है (SHA-256 फ़िंगरप्रिंट):

```
5C:FF:F7:5F:9D:D8:99:DF:5D:AB:B5:5E:80:EA:E6:4B:3B:22:79:4C:35:B9:81:E7:2D:8B:68:DB:F2:51:0F:BE
```

## सोर्स कोड से बनाना

1. फ़ोल्डर को Android Studio में खोलें (**File → Open**)। Gradle Wrapper 8.11.1, Android Gradle Plugin 8.9.2, JDK 17 या नया, Android SDK 35।
2. बिल्ड वेरिएंट `githubDebug` चुनें और **Run ▶** दबाएँ, या टर्मिनल में:
   ```
   ./gradlew assembleGithubDebug
   ```
3. साइन की गई रिलीज़ बिल्ड के लिए प्रोजेक्ट फ़ोल्डर में `github-signing.properties` फ़ाइल बनाएँ (Git इसे अनदेखा करता है) जिसमें `storeFile`, `storePassword`, `keyAlias` और `keyPassword` हों, फिर `./gradlew assembleGithubRelease` चलाएँ।
4. टेस्ट: `./gradlew testGithubDebugUnitTest` (यूनिट टेस्ट तथा Robolectric से स्क्रीन और PDF जाँच)।

तकनीक: Java, Android फ़्रेमवर्क व्यू (AndroidX के बिना), PdfBox-Android; `minSdk 24`, `targetSdk 35`।

## लाइसेंस

Apache License 2.0 – देखें [LICENSE](LICENSE)।

तृतीय-पक्ष घटक: [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) 2.0.27.0 (Apache License 2.0), जिसमें Bouncy Castle (MIT जैसी Bouncy Castle लाइसेंस) शामिल है।

---

*इस पेज के अनुवाद AI की मदद से बनाए गए हैं।*
