package com.example.feature.finance.domain

import com.example.core.i18n.AppLanguage

data class InvoicePdfLabels(
    val quotationTitle: String,
    val invoiceTitle: String,
    val docNo: String,
    val date: String,
    val client: String,
    val event: String,
    val venue: String,
    val phone: String,
    val colDescription: String,
    val colDetails: String,
    val colAmount: String,
    val basePackage: String,
    val extraPlates: String,
    val damageRecovery: String,
    val lodgingAddOn: String,
    val travelsAddOn: String,
    val printingAddOn: String,
    val discount: String,
    val subtotal: String,
    val gst: String,
    val grandTotal: String,
    val paidReceived: String,
    val balanceDue: String,
    val paymentSlabs: String,
    val statusPaid: String,
    val statusDue: String,
    val termsHeading: String,
    val authSign: String,
    val clientSign: String,
    val footer: String
)

object InvoicePdfLocalization {
    fun labelsFor(lang: AppLanguage): InvoicePdfLabels = when (lang) {
        AppLanguage.ENGLISH -> InvoicePdfLabels(
            quotationTitle = "CLIENT QUOTATION",
            invoiceTitle = "FINAL INVOICE / RECEIPT",
            docNo = "Document No", date = "Date", client = "Client", event = "Event",
            venue = "Venue", phone = "Phone",
            colDescription = "Line Item", colDetails = "Details", colAmount = "Amount (₹)",
            basePackage = "Base Event Package", extraPlates = "Extra Plates (Auto)",
            damageRecovery = "Damage / Loss Recovery", lodgingAddOn = "Hotel Lodging & Rooms",
            travelsAddOn = "Travels & Fleet", printingAddOn = "Printing & Branding",
            discount = "Discount", subtotal = "Taxable Subtotal", gst = "GST",
            grandTotal = "Grand Total Receivable", paidReceived = "Amount Received",
            balanceDue = "Balance Due", paymentSlabs = "Payment Schedule / Slabs",
            statusPaid = "PAID", statusDue = "DUE", termsHeading = "Terms & Notes",
            authSign = "Authorized Signatory", clientSign = "Client Acceptance",
            footer = "Generated offline by EventDesk Pro • Plan • Manage • Deliver"
        )
        AppLanguage.BENGALI -> InvoicePdfLabels(
            quotationTitle = "ক্লায়েন্ট কোটেশন",
            invoiceTitle = "চূড়ান্ত বিল / রসিদ",
            docNo = "নম্বর", date = "তারিখ", client = "ক্লায়েন্ট", event = "অনুষ্ঠান",
            venue = "স্থান", phone = "ফোন",
            colDescription = "বিবরণ", colDetails = "তথ্য", colAmount = "পরিমাণ (₹)",
            basePackage = "মূল প্যাকেজ", extraPlates = "অতিরিক্ত প্লেট",
            damageRecovery = "ক্ষতিপূরণ আদায়", lodgingAddOn = "হোটেল ও রুম",
            travelsAddOn = "গাড়ি ও ট্রাভেলস", printingAddOn = "প্রিন্টিং ও ব্র্যান্ডিং",
            discount = "ছাড়", subtotal = "করযোগ্য মোট", gst = "জিএসটি (GST)",
            grandTotal = "সর্বমোট বিল", paidReceived = "জমা প্রাপ্ত",
            balanceDue = "বাকি টাকা", paymentSlabs = "পেমেন্ট কিস্তির তালিকা",
            statusPaid = "পরিশোধিত", statusDue = "বাকি", termsHeading = "শর্তাবলী ও নোট",
            authSign = "কর্তৃপক্ষের স্বাক্ষর", clientSign = "ক্লায়েন্টের স্বাক্ষর",
            footer = "EventDesk Pro দ্বারা অফলাইনে তৈরি • Plan • Manage • Deliver"
        )
        AppLanguage.HINDI -> InvoicePdfLabels(
            quotationTitle = "क्लाइंट कोटेशन",
            invoiceTitle = "अंतिम बिल / रसीद",
            docNo = "दस्तावेज़ सं.", date = "तिथि", client = "क्लाइंट", event = "आयोजन",
            venue = "स्थान", phone = "फ़ोन",
            colDescription = "विवरण", colDetails = "जानकारी", colAmount = "राशि (₹)",
            basePackage = "बेस पैकेज", extraPlates = "अतिरिक्त प्लेटें",
            damageRecovery = "क्षति वसूली", lodgingAddOn = "होटल व कमरे",
            travelsAddOn = "यात्रा व वाहन", printingAddOn = "प्रिंटिंग व ब्रांडिंग",
            discount = "छूट", subtotal = "करयोग्य उप-योग", gst = "जीएसटी (GST)",
            grandTotal = "कुल देय राशि", paidReceived = "प्राप्त राशि",
            balanceDue = "बकाया राशि", paymentSlabs = "भुगतान किश्तें",
            statusPaid = "भुगतान पूर्ण", statusDue = "बकाया", termsHeading = "नियम एवं शर्तें",
            authSign = "अधिकृत हस्ताक्षर", clientSign = "क्लाइंट हस्ताक्षर",
            footer = "EventDesk Pro द्वारा ऑफ़लाइन निर्मित • Plan • Manage • Deliver"
        )
        AppLanguage.ODIA -> InvoicePdfLabels(
            quotationTitle = "କ୍ଲାଏଣ୍ଟ କୋଟେସନ",
            invoiceTitle = "ଚୂଡ଼ାନ୍ତ ବିଲ୍ / ରସିଦ",
            docNo = "ନମ୍ବର", date = "ତାରିଖ", client = "କ୍ଲାଏଣ୍ଟ", event = "କାର୍ଯ୍ୟକ୍ରମ",
            venue = "ସ୍ଥାନ", phone = "ଫୋନ୍",
            colDescription = "ବିବରଣୀ", colDetails = "ତଥ୍ୟ", colAmount = "ପରିମାଣ (₹)",
            basePackage = "ମୂଳ ପ୍ୟାକେଜ୍", extraPlates = "ଅତିରିକ୍ତ ପ୍ଲେଟ୍",
            damageRecovery = "କ୍ଷତିପୂରଣ", lodgingAddOn = "ହୋଟେଲ ରୁମ୍",
            travelsAddOn = "ଯାତ୍ରା ଓ ଗାଡ଼ି", printingAddOn = "ପ୍ରିଣ୍ଟିଂ ଓ ବ୍ରାଣ୍ଡିଂ",
            discount = "ରିହାତି", subtotal = "ମୋଟ", gst = "ଜିଏସଟି (GST)",
            grandTotal = "ସର୍ବମୋଟ ଦେୟ", paidReceived = "ପ୍ରାପ୍ତ ଅର୍ଥ",
            balanceDue = "ବାକି ଅର୍ଥ", paymentSlabs = "ପେମେଣ୍ଟ କିସ୍ତି",
            statusPaid = "ପଇଠ", statusDue = "ବାକି", termsHeading = "ସର୍ତ୍ତାବଳୀ",
            authSign = "ଅଧିକୃତ ସ୍ୱାକ୍ଷର", clientSign = "କ୍ଲାଏଣ୍ଟ ସ୍ୱାକ୍ଷର",
            footer = "EventDesk Pro ଦ୍ୱାରା ଅଫଲାଇନରେ ପ୍ରସ୍ତୁତ"
        )
        AppLanguage.TAMIL -> InvoicePdfLabels(
            quotationTitle = "வாடிக்கையாளர் விலைப்பட்டியல்",
            invoiceTitle = "இறுதி பில் / ரசீது",
            docNo = "எண்", date = "தேதி", client = "வாடிக்கையாளர்", event = "நிகழ்வு",
            venue = "இடம்", phone = "தொலைபேசி",
            colDescription = "விபரம்", colDetails = "தகவல்", colAmount = "தொகை (₹)",
            basePackage = "அடிப்படை தொகுப்பு", extraPlates = "கூடுதல் தட்டுகள்",
            damageRecovery = "சேத இழப்பீடு", lodgingAddOn = "ஹோட்டல் அறைகள்",
            travelsAddOn = "பயணம் & வாகனங்கள்", printingAddOn = "அச்சிடுதல்",
            discount = "தள்ளுபடி", subtotal = "வரிக்கு உட்பட்ட தொகை", gst = "ஜிஎஸ்டி (GST)",
            grandTotal = "மொத்த தொகை", paidReceived = "பெற்ற தொகை",
            balanceDue = "மீதி தொகை", paymentSlabs = "கட்டண தவணைகள்",
            statusPaid = "செலுத்தப்பட்டது", statusDue = "நிலுவை", termsHeading = "விதிமுறைகள்",
            authSign = "அங்கீகரிக்கப்பட்ட கையொப்பம்", clientSign = "வாடிக்கையாளர் கையொப்பம்",
            footer = "EventDesk Pro ஆஃப்லைன் அறிக்கை"
        )
        AppLanguage.TELUGU -> InvoicePdfLabels(
            quotationTitle = "క్లయింట్ కొటేషన్",
            invoiceTitle = "తుది బిల్లు / రసీదు",
            docNo = "సంఖ్య", date = "తేదీ", client = "క్లయింట్", event = "ఈవెంట్",
            venue = "వేదిక", phone = "ఫోన్",
            colDescription = "వివరం", colDetails = "సమాచారం", colAmount = "మొత్తం (₹)",
            basePackage = "బేస్ ప్యాకేజీ", extraPlates = "అదనపు ప్లేట్లు",
            damageRecovery = "నష్టపరిహారం", lodgingAddOn = "హోటల్ గదులు",
            travelsAddOn = "ప్రయాణం & వాహనాలు", printingAddOn = "ప్రింటింగ్ & బ్రాండింగ్",
            discount = "తగ్గింపు", subtotal = "ఉప-మొత్తం", gst = "జీఎస్టీ (GST)",
            grandTotal = "మొత్తం బిల్లు", paidReceived = "అందిన మొత్తం",
            balanceDue = "బాకీ మొత్తం", paymentSlabs = "చెల్లింపు వాయిదాలు",
            statusPaid = "చెల్లించబడింది", statusDue = "బాకీ", termsHeading = "నిబంధనలు",
            authSign = "అధికృత సంతకం", clientSign = "క్లయింట్ సంతకం",
            footer = "EventDesk Pro ఆఫ్‌లైన్ ద్వారా రూపొందించబడింది"
        )
        AppLanguage.KANNADA -> InvoicePdfLabels(
            quotationTitle = "ಕ್ಲೈಂಟ್ ಕೊಟೇಶನ್",
            invoiceTitle = "ಅಂತಿಮ ಬಿಲ್ / ರಶೀದಿ",
            docNo = "ಸಂಖ್ಯೆ", date = "ದಿನಾಂಕ", client = "ಕ್ಲೈಂಟ್", event = "ಕಾರ್ಯಕ್ರಮ",
            venue = "ಸ್ಥಳ", phone = "ಫೋನ್",
            colDescription = "ವಿವರ", colDetails = "ಮಾಹಿತಿ", colAmount = "ಮೊತ್ತ (₹)",
            basePackage = "ಮೂಲ ಪ್ಯಾಕೇಜ್", extraPlates = "ಹೆಚ್ಚುವರಿ ತಟ್ಟೆಗಳು",
            damageRecovery = "ಹಾನಿ ವಸೂಲಿ", lodgingAddOn = "ಹೋಟೆಲ್ ಕೊಠಡಿಗಳು",
            travelsAddOn = "ಪ್ರಯಾಣ ಮತ್ತು ವಾಹನಗಳು", printingAddOn = "ಪ್ರಿಂಟಿಂಗ್ ಮತ್ತು ಬ್ರ್ಯಾಂಡಿಂಗ್",
            discount = "ರಿಯಾಯಿತಿ", subtotal = "ಉಪ-ಮೊತ್ತ", gst = "ಜಿಎಸ್‌ಟಿ (GST)",
            grandTotal = "ಒಟ್ಟು ಮೊತ್ತ", paidReceived = "ಪಡೆದ ಮೊತ್ತ",
            balanceDue = "ಬಾಕಿ ಮೊತ್ತ", paymentSlabs = "ಪಾವತಿ ಕಂತುಗಳು",
            statusPaid = "ಪಾವತಿಯಾಗಿದೆ", statusDue = "ಬಾಕಿ", termsHeading = "ಷರತ್ತುಗಳು",
            authSign = "ಅಧಿಕೃತ ಸಹಿ", clientSign = "ಕ್ಲೈಂಟ್ ಸಹಿ",
            footer = "EventDesk Pro ಆಫ್‌ಲೈನ್‌ನಲ್ಲಿ ರಚಿಸಲಾಗಿದೆ"
        )
        AppLanguage.MALAYALAM -> InvoicePdfLabels(
            quotationTitle = "ക്ലയന്റ് കൊട്ടേഷൻ",
            invoiceTitle = "അന്തിമ ബിൽ / രസീത്",
            docNo = "നമ്പർ", date = "തീയതി", client = "ക്ലയന്റ്", event = "ചടങ്ങ്",
            venue = "സ്ഥലം", phone = "ഫോൺ",
            colDescription = "വിവരണം", colDetails = "വിശദാംശങ്ങൾ", colAmount = "തുക (₹)",
            basePackage = "അടിസ്ഥാന പാക്കേജ്", extraPlates = "അധിക പ്ലേറ്റുകൾ",
            damageRecovery = "നഷ്ടപരിഹാരം", lodgingAddOn = "ഹോട്ടൽ മുറികൾ",
            travelsAddOn = "യാത്രയും വാഹനങ്ങളും", printingAddOn = "പ്രിന്റിംഗും ബ്രാൻഡിംഗും",
            discount = "കിഴിവ്", subtotal = "ആകെ തുക", gst = "ജിഎസ്ടി (GST)",
            grandTotal = "മൊത്തം ബിൽ", paidReceived = "ലഭിച്ച തുക",
            balanceDue = "ബാക്കി തുക", paymentSlabs = "പേയ്‌മെന്റ് ഗഡുക്കൾ",
            statusPaid = "നൽകി", statusDue = "ബാക്കി", termsHeading = "നിബന്ധനകൾ",
            authSign = "അംഗീകൃത ഒപ്പ്", clientSign = "ക്ലയന്റ് ഒപ്പ്",
            footer = "EventDesk Pro ഓഫ്‌ലൈനിൽ നിർമ്മിച്ചത്"
        )
    }
}
