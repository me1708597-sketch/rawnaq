package com.example.data

import com.example.R
import com.example.model.CatalogCategory
import com.example.model.CatalogProduct
import com.example.model.ProductCategory
import com.example.model.StoreCategory
import com.example.model.StoreProduct
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

object CatalogDataSource {

    const val FREE_SHIPPING_THRESHOLD = 1500.0
    const val STANDARD_SHIPPING_FEE = 65.0

    val promoDiscounts: Map<String, Double> = mapOf(
        "MISR15" to 0.15,
        "RAWNAQ15" to 0.15,
        "CAIRO10" to 0.10
    )

    val deliveryCities: List<String> = listOf(
        "القاهرة",
        "الجيزة",
        "الإسكندرية",
        "الدقهلية (المنصورة)",
        "الشرقية (الزقازيق)",
        "الغربية (طنطا)",
        "القليوبية",
        "بورسعيد",
        "الإسماعيلية",
        "السويس",
        "أسيوط",
        "الأقصر",
        "أسوان",
        "شرم الشيخ",
        "الغردقة"
    )

    val categoryAccentPresets: List<Long> = listOf(
        0xFF8E3B4E,
        0xFFC68B59,
        0xFFA05B6F,
        0xFF3D6B5E,
        0xFF5A4E7C,
        0xFF9C523B
    )

    val defaultCategories: List<CatalogCategory> = listOf(
        CatalogCategory(
            id = ProductCategory.FASHION.code,
            title = ProductCategory.FASHION.arabicTitle,
            subtitle = ProductCategory.FASHION.subtitle,
            accentHex = 0xFF8E3B4E,
            imageRes = R.drawable.img_fashion_collection_1796980536091,
            sortOrder = 1
        ),
        CatalogCategory(
            id = ProductCategory.MAKEUP.code,
            title = ProductCategory.MAKEUP.arabicTitle,
            subtitle = ProductCategory.MAKEUP.subtitle,
            accentHex = 0xFFC68B59,
            imageRes = R.drawable.img_makeup_beauty_1796980535434,
            sortOrder = 2
        ),
        CatalogCategory(
            id = ProductCategory.BEAUTY_TOOLS.code,
            title = ProductCategory.BEAUTY_TOOLS.arabicTitle,
            subtitle = ProductCategory.BEAUTY_TOOLS.subtitle,
            accentHex = 0xFFA05B6F,
            imageRes = R.drawable.img_makeup_beauty_1796980535434,
            sortOrder = 3
        ),
        CatalogCategory(
            id = ProductCategory.HEALTH.code,
            title = ProductCategory.HEALTH.arabicTitle,
            subtitle = ProductCategory.HEALTH.subtitle,
            accentHex = 0xFF3D6B5E,
            imageRes = R.drawable.img_wellness_care_1796980534612,
            sortOrder = 4
        )
    )

    val products: List<CatalogProduct> = listOf(
        // --- 1. الملابس الجاهزة (Ready-to-Wear Fashion) ---
        CatalogProduct(
            id = "fashion_silk_dress",
            title = "فستان حريري منسدل",
            brand = "دار رونق للأزياء",
            category = ProductCategory.FASHION,
            price = 1450.0,
            originalPrice = 1750.0,
            rating = 4.9,
            reviewCount = 128,
            badge = "الأكثر مبيعاً",
            description = "فستان ميدي بقصّة انسيابية ناعمة من الساتان الحريري الفاخر، مصمم ليمنحك إطلالة أنثوية راقية في المناسبات والسهرات.",
            highlights = listOf("قماش ساتان حريري ناعم", "بطانة داخلية مريحة وخفيفة", "قصّة خصر محددة تناسب مختلف الأجسام"),
            variants = listOf("S - وردي دافئ", "M - وردي دافئ", "L - وردي دافئ", "M - شامبين"),
            variantSwatches = listOf(0xFFC99394, 0xFFC99394, 0xFFC99394, 0xFFE5D2BE),
            accentHex = 0xFF8E3B4E,
            imageRes = R.drawable.img_fashion_collection_1796980536091,
            usageTip = "يفضّل الغسيل الجاف أو اليدوي بماء بارد للحفاظ على لمعان الحرير الطبيعي.",
            featured = true
        ),
        CatalogProduct(
            id = "fashion_linen_blazer",
            title = "بليزر كتان عاجي مفصّل",
            brand = "أتيليه القاهرة",
            category = ProductCategory.FASHION,
            price = 1250.0,
            originalPrice = 1490.0,
            rating = 4.8,
            reviewCount = 84,
            badge = "جديد",
            description = "جاكيت بليزر عملي وأنيق من الكتان الطبيعي المسامي بلون عاجي ناصع مع أزرار صدفية فاخرة لإطلالة عمل متجددة في أجواء مصر.",
            highlights = listOf("كتان مصري طبيعي مهوّى مناسب للصيف", "أزرار صدفية أصلية متينة", "جيوب أمامية مخفية بتفصيل دقيق"),
            variants = listOf("S - عاجي", "M - عاجي", "L - عاجي", "XL - رملي"),
            variantSwatches = listOf(0xFFF3EDE2, 0xFFF3EDE2, 0xFFF3EDE2, 0xFFD9C7B4),
            accentHex = 0xFFC68B59,
            imageRes = R.drawable.img_fashion_collection_1796980536091,
            usageTip = "نسّقيه مع بنطال واسع أو فوق فستان حريري لإطلالة صباحية ومسائية متكاملة.",
            featured = true
        ),
        CatalogProduct(
            id = "fashion_crepe_abaya",
            title = "عباية كريب ناعمة بتطريز هادئ",
            brand = "سَنا",
            category = ProductCategory.FASHION,
            price = 1650.0,
            originalPrice = null,
            rating = 4.9,
            reviewCount = 156,
            badge = "تشكيلة حصرية",
            description = "عباية يومية راقية من قماش الكريب خفيف الوزن مع تطريز يدوي ناعم على الأكمام وطرحة متناسقة.",
            highlights = listOf("كريب فائق النعومة لا يتجعد", "تطريز بخيوط ذهبية هادئة", "تشمل طرحة شيفون مطابقة"),
            variants = listOf("52 - أسود فاحم", "54 - أسود فاحم", "56 - موكا داكن", "58 - موكا داكن"),
            variantSwatches = listOf(0xFF232023, 0xFF232023, 0xFF5D4641, 0xFF5D4641),
            accentHex = 0xFF5A3743,
            imageRes = R.drawable.img_fashion_collection_1796980536091,
            usageTip = "تُكوى بالبخار الخفيف من الجهة الداخلية للحفاظ على انسيابية القماش.",
            featured = false
        ),
        CatalogProduct(
            id = "fashion_cotton_set",
            title = "طقم قطن مصري عضوي مريح",
            brand = "دار رونق للأزياء",
            category = ProductCategory.FASHION,
            price = 950.0,
            originalPrice = 1150.0,
            rating = 4.7,
            reviewCount = 67,
            badge = "قطن مصري",
            description = "طقم من قطعتين (قميص واسع وبنطال مريح) من القطن المصري طويل التيلة لإطلالة يومية أنيقة ومريحة.",
            highlights = listOf("قطن مصري 100% لطيف على البشرة", "خياطة مرنة للخصر", "ثبات ألوان بعد الغسيل المتكرر"),
            variants = listOf("S - بيج فاتح", "M - بيج فاتح", "L - زيتوني ناعم"),
            variantSwatches = listOf(0xFFE7D8C9, 0xFFE7D8C9, 0xFF81917F),
            accentHex = 0xFF6B7B69,
            imageRes = R.drawable.img_fashion_collection_1796980536091,
            usageTip = "مثالي للخروج اليومي والسفر والتنسيق السريع مع حذاء رياضي أبيض.",
            featured = false
        ),

        // --- 2. المكياج (Makeup) ---
        CatalogProduct(
            id = "makeup_velvet_lip",
            title = "أحمر شفاه مخملي مطفي",
            brand = "لمسة فيلفت",
            category = ProductCategory.MAKEUP,
            price = 340.0,
            originalPrice = 420.0,
            rating = 4.9,
            reviewCount = 243,
            badge = "الأكثر مبيعاً",
            description = "أحمر شفاه غني بالأصباغ وزبدة الشيا يمنحك لوناً مخملياً مركزاً من تمريرة واحدة دون أن يسبب جفاف الشفاه.",
            highlights = listOf("ثبات يدوم حتى 10 ساعات", "تركيبة مرطبة بفيتامين E وزبدة الشيا", "خالي من البارابين والعطور القاسية"),
            variants = listOf("عنابي مخملي", "وردي توتي", "نود كراميل", "مرجاني دافئ"),
            variantSwatches = listOf(0xFF7B1F35, 0xFFA6425B, 0xFFB87B6C, 0xFFD46A5E),
            accentHex = 0xFF8E243B,
            imageRes = R.drawable.img_makeup_beauty_1796980535434,
            usageTip = "حددي الشفاه أولاً بقلم متناسق ثم مرري اللون من المنتصف نحو الأطراف.",
            featured = true
        ),
        CatalogProduct(
            id = "makeup_eyeshadow_palette",
            title = "باليت ظلال عيون غروب النيل",
            brand = "أورا كوزمتكس",
            category = ProductCategory.MAKEUP,
            price = 780.0,
            originalPrice = 920.0,
            rating = 4.8,
            reviewCount = 179,
            badge = "إصدار محدود",
            description = "لوحة ظلال فاخرة تضم 12 درجة متناغمة بين الألوان الترابية المطفية واللمعات الذهبية البرونزية سهلة الدمج.",
            highlights = listOf("12 درجة مطفية ولامعة عالية الوضوح", "ملمس حريري يندمج بدون تكتل", "مزودة بمرآة داخلية أنيقة"),
            variants = listOf("درجات دافئة 01", "درجات وردية 02"),
            variantSwatches = listOf(0xFFC28E62, 0xFFD08D96),
            accentHex = 0xFFC68B59,
            imageRes = R.drawable.img_makeup_beauty_1796980535434,
            usageTip = "ضعي برايمر خفيفاً على الجفن قبل تطبيق الدرجات اللامعة لزيادة الإشراق.",
            featured = true
        ),
        CatalogProduct(
            id = "makeup_glow_foundation",
            title = "سيروم أساس مضيء SPF 30",
            brand = "نضارة برو",
            category = ProductCategory.MAKEUP,
            price = 620.0,
            originalPrice = null,
            rating = 4.7,
            reviewCount = 112,
            badge = "جديد",
            description = "كريم أساس خفيف بتركيبة السيروم والهيالورونيك أسيد يمنح البشرة تغطية متوسطة قابلة للبناء وإشراقة صحية طبيعية.",
            highlights = listOf("غني بحمض الهيالورونيك والنياسيناميد", "حماية من الشمس SPF 30", "لا يسد المسام ومناسب للبشرة الحساسة"),
            variants = listOf("عاجي فاتح 10", "رملي دافئ 20", "عسلي متوسط 30", "برونزي ناعم 40"),
            variantSwatches = listOf(0xFFF3DEC9, 0xFFE3C2A3, 0xFFCBA079, 0xFFAE7F58),
            accentHex = 0xFFD29B74,
            imageRes = R.drawable.img_hero_boutique_1796980536037,
            usageTip = "رجّي العبوة جيداً ووزعي قطرتين بإسفنجة رطبة من منتصف الوجه للخارج.",
            featured = false
        ),
        CatalogProduct(
            id = "makeup_cream_blush",
            title = "أحمر خدود كريمي ناعم",
            brand = "لمسة فيلفت",
            category = ProductCategory.MAKEUP,
            price = 310.0,
            originalPrice = 380.0,
            rating = 4.8,
            reviewCount = 95,
            badge = null,
            description = "بلاشر كريمي خفيف يذوب على البشرة فوراً ليمنح الخدين تورّداً طبيعياً ناعماً يدوم طوال اليوم.",
            highlights = listOf("دمج سلس بأطراف الأصابع أو الفرشاة", "لمسة ندية غير دهنية", "مناسب للخدين والشفاه معاً"),
            variants = listOf("وردي بيتال", "خوخي مشمس", "توتي هادئ"),
            variantSwatches = listOf(0xFFE08C99, 0xFFE6977B, 0xFFAD5266),
            accentHex = 0xFFD97283,
            imageRes = R.drawable.img_makeup_beauty_1796980535434,
            usageTip = "ربّتي كمية صغيرة على تفاحة الخد وادمجيها لأعلى باتجاه الصدغ.",
            featured = false
        ),

        // --- 3. أدوات التجميل (Beauty Tools) ---
        CatalogProduct(
            id = "tools_brush_set",
            title = "طقم فرش مكياج ذهبي وردي (8 قطع)",
            brand = "تولز أتيليه",
            category = ProductCategory.BEAUTY_TOOLS,
            price = 540.0,
            originalPrice = 690.0,
            rating = 4.9,
            reviewCount = 198,
            badge = "توفير 22%",
            description = "مجموعة متكاملة من 8 فرش احترافية بشعيرات نباتية فائقة النعومة ومقابض مطلية باللون الذهبي الوردي مع حافظة مخملية.",
            highlights = listOf("شعيرات نباتية كثيفة لا تتساقط", "تشمل فرش الوجه والكونتور والعيون", "سهلة التنظيف وسريعة الجفاف"),
            variants = listOf("طقم كامل 8 قطع", "طقم سفر 5 قطع"),
            variantSwatches = listOf(0xFFE4B4A2, 0xFFD5A291),
            accentHex = 0xFFC58A7E,
            imageRes = R.drawable.img_makeup_beauty_1796980535434,
            usageTip = "اغسلي الفرش مرة أسبوعياً بشامبو لطيف واتركيها تجف أفقياً.",
            featured = true
        ),
        CatalogProduct(
            id = "tools_gua_sha",
            title = "أداة غوا شا من الكوارتز الوردي الطبيعي",
            brand = "سيرين سبا",
            category = ProductCategory.BEAUTY_TOOLS,
            price = 290.0,
            originalPrice = null,
            rating = 4.8,
            reviewCount = 141,
            badge = "طبيعي 100%",
            description = "حجر غوا شا مصقول يدوياً من الكوارتز الوردي الأصلي لتدليك الوجه وتنشيط الدورة الدموية وتقليل الانتفاخ الصباحي.",
            highlights = listOf("كوارتز وردي أصلي بارد الملمس", "حواف مصقولة تناسب خط الفك والخدين", "تعزز امتصاص السيروم والكريمات"),
            variants = listOf("كوارتز وردي", "يشم أخضر"),
            variantSwatches = listOf(0xFFF2C2CE, 0xFF8BB79D),
            accentHex = 0xFFD88EA0,
            imageRes = R.drawable.img_makeup_beauty_1796980535434,
            usageTip = "مرري الأداة بلطف بزاوية 15 درجة من المنتصف للخارج بعد وضع بضع قطرات من الزيت.",
            featured = true
        ),
        CatalogProduct(
            id = "tools_jade_roller",
            title = "رولر تدليك الوجه المزدوج",
            brand = "سيرين سبا",
            category = ProductCategory.BEAUTY_TOOLS,
            price = 360.0,
            originalPrice = 450.0,
            rating = 4.7,
            reviewCount = 88,
            badge = null,
            description = "مدلك وجه برأسين مختلفين للوجه ومحيط العينين، يساعد على شد البشرة وتهدئتها بعد يوم طويل.",
            highlights = listOf("تصميم صامت ومقبض معدني متين", "رأس صغير لمنطقة تحت العين", "مثالي مع الماسكات الورقية"),
            variants = listOf("كوارتز وردي", "أوبسيديان أسود"),
            variantSwatches = listOf(0xFFF2C2CE, 0xFF313136),
            accentHex = 0xFFB87081,
            imageRes = R.drawable.img_makeup_beauty_1796980535434,
            usageTip = "احفظيه في الثلاجة لمدة 15 دقيقة قبل الاستخدام لتقليل انتفاخ العينين فوراً.",
            featured = false
        ),
        CatalogProduct(
            id = "tools_blending_sponge",
            title = "إسفنجة دمج احترافية مزدوجة",
            brand = "تولز أتيليه",
            category = ProductCategory.BEAUTY_TOOLS,
            price = 185.0,
            originalPrice = null,
            rating = 4.6,
            reviewCount = 74,
            badge = "خالية من اللاتكس",
            description = "عبوة تحتوي على إسفنجتين فائقتي النعومة بحافة مشطوفة للدمج الدقيق تحت العين وحول الأنف.",
            highlights = listOf("تتضاعف عند التبليل ولا تمتص المنتج", "خالية من اللاتكس ومضادة للبكتيريا", "نتيجة ناعمة خالية من الخطوط"),
            variants = listOf("عبوة ثنائية - وردي وعاجي"),
            variantSwatches = listOf(0xFFE5A1AA),
            accentHex = 0xFFD98792,
            imageRes = R.drawable.img_makeup_beauty_1796980535434,
            usageTip = "بللي الإسفنجة بالماء واعصريها جيداً بمنشفة قبل استخدام كريم الأساس.",
            featured = false
        ),

        // --- 4. الصحة والعناية (Health & Wellness) ---
        CatalogProduct(
            id = "health_vitc_serum",
            title = "سيروم فيتامين سي النقي 20%",
            brand = "نقاء بوتانيكال",
            category = ProductCategory.HEALTH,
            price = 590.0,
            originalPrice = 720.0,
            rating = 4.9,
            reviewCount = 310,
            badge = "الأكثر مبيعاً",
            description = "سيروم مركز بفيتامين سي وحمض الفيروليك ومستخلص البابونج لتفتيح البقع الداكنة وتوحيد لون البشرة وتعزيز الكولاجين.",
            highlights = listOf("تركيز 20% فيتامين سي مستقر", "زجاجة عنبرية لحماية المكونات من الأكسدة", "مناسب للاستخدام الصباحي قبل الواقي"),
            variants = listOf("30 مل", "50 مل"),
            variantSwatches = listOf(0xFFD9953B, 0xFFC27C23),
            accentHex = 0xFF3D6B5E,
            imageRes = R.drawable.img_wellness_care_1796980534612,
            usageTip = "ضعي 3 قطرات صباحاً على بشرة نظيفة وجافة ثم اتبعيه بمرطب وواقي شمس.",
            featured = true
        ),
        CatalogProduct(
            id = "health_marine_collagen",
            title = "كبسولات كولاجين بحري مع البيوتين",
            brand = "فيتال بيوتي",
            category = ProductCategory.HEALTH,
            price = 680.0,
            originalPrice = 820.0,
            rating = 4.8,
            reviewCount = 164,
            badge = "مكمل غذائي",
            description = "تركيبة مدروسة من ببتيدات الكولاجين البحري المتحلل مع البيوتين والزنك لدعم مرونة البشرة وصحة الشعر والأظافر.",
            highlights = listOf("60 كبسولة تكفي لمدة شهر كامل", "مدعّم بالبيوتين وفيتامين C للامتصاص", "خالٍ من الجلوتين والألوان الصناعية"),
            variants = listOf("60 كبسولة", "120 كبسولة"),
            variantSwatches = listOf(0xFF477367, 0xFF31564C),
            accentHex = 0xFF3D6B5E,
            imageRes = R.drawable.img_wellness_care_1796980534612,
            usageTip = "تؤخذ كبسولتان يومياً مع كوب ماء بعد وجبة الإفطار.",
            featured = true
        ),
        CatalogProduct(
            id = "health_botanical_oil",
            title = "زيت اللافندر والأوكالبتوس العطري",
            brand = "نقاء بوتانيكال",
            category = ProductCategory.HEALTH,
            price = 320.0,
            originalPrice = null,
            rating = 4.8,
            reviewCount = 92,
            badge = "عضوي",
            description = "مزيج علاجي نقي 100% من الزيوت الأساسية المقطرة بالبخار للاسترخاء العميق، تحسين جودة النوم، وإنعاش التنفس.",
            highlights = listOf("مستخلصات عضوية نقية بدون إضافات", "مناسب للفواحات أو التدليك المخفف", "يخفف التوتر والإرهاق المسائي"),
            variants = listOf("30 مل - لافندر وأوكالبتوس", "30 مل - برتقال وبابونج"),
            variantSwatches = listOf(0xFF5D7A6E, 0xFFD2934C),
            accentHex = 0xFF4B7566,
            imageRes = R.drawable.img_wellness_care_1796980534612,
            usageTip = "أضيفي 4 قطرات إلى الفواحة الكهربائية قبل النوم بـ 20 دقيقة.",
            featured = false
        ),
        CatalogProduct(
            id = "health_night_cream",
            title = "كريم الترطيب الليلي النباتي",
            brand = "نقاء بوتانيكال",
            category = ProductCategory.HEALTH,
            price = 480.0,
            originalPrice = 580.0,
            rating = 4.9,
            reviewCount = 137,
            badge = "ترطيب عميق",
            description = "كريم غني بالسيراميد وزبدة الكاكاو والبابونج يرمم حاجز البشرة أثناء النوم ويمنحك ملمساً مخملياً في الصباح.",
            highlights = listOf("يعيد بناء حاجز البشرة الطبيعي", "قوام كريمي غني سريع الامتصاص", "عبوة زجاجية صديقة للبيئة"),
            variants = listOf("50 مل - عادي", "100 مل - حجم اقتصادي"),
            variantSwatches = listOf(0xFFE7D3BE, 0xFFD9BE9F),
            accentHex = 0xFF7D5D48,
            imageRes = R.drawable.img_wellness_care_1796980534612,
            usageTip = "وزعي كمية بحجم حبة اللوز على الوجه والرقبة كخطوة أخيرة في روتينك المسائي.",
            featured = false
        )
    )

    fun defaultDrawableForCategory(category: ProductCategory): Int = when (category) {
        ProductCategory.FASHION -> R.drawable.img_fashion_collection_1796980536091
        ProductCategory.MAKEUP, ProductCategory.BEAUTY_TOOLS -> R.drawable.img_makeup_beauty_1796980535434
        ProductCategory.HEALTH -> R.drawable.img_wellness_care_1796980534612
    }

    fun defaultDrawableForCategoryId(categoryId: String): Int =
        when (categoryId) {
            ProductCategory.FASHION.code -> R.drawable.img_fashion_collection_1796980536091
            ProductCategory.MAKEUP.code, ProductCategory.BEAUTY_TOOLS.code -> R.drawable.img_makeup_beauty_1796980535434
            ProductCategory.HEALTH.code -> R.drawable.img_wellness_care_1796980534612
            else -> R.drawable.img_hero_boutique_1796980536037
        }

    fun defaultAccentForCategory(category: ProductCategory): Long = when (category) {
        ProductCategory.FASHION -> 0xFF8E3B4E
        ProductCategory.MAKEUP -> 0xFFC68B59
        ProductCategory.BEAUTY_TOOLS -> 0xFFA05B6F
        ProductCategory.HEALTH -> 0xFF3D6B5E
    }

    fun mergeWithCloudCategories(cloudCategories: List<StoreCategory>): List<CatalogCategory> {
        val defaultsById = defaultCategories.associateBy { it.id }
        val cloudById = cloudCategories.associateBy { it.id }

        val mergedDefaults = defaultCategories.map { base ->
            val cloud = cloudById[base.id]
            cloud?.toCatalogCategory(base) ?: base
        }

        val customCloud = cloudCategories
            .filter { !defaultsById.containsKey(it.id) }
            .map { it.toCatalogCategory(null) }

        return (mergedDefaults + customCloud).sortedBy { it.sortOrder }
    }

    fun StoreCategory.toCatalogCategory(fallback: CatalogCategory?): CatalogCategory {
        return CatalogCategory(
            id = id,
            title = title.ifBlank { fallback?.title ?: "قسم مميز" },
            subtitle = subtitle.ifBlank { fallback?.subtitle ?: "تشكيلة مختارة بعناية" },
            accentHex = accentHex,
            imageRes = fallback?.imageRes ?: defaultDrawableForCategoryId(id),
            imageBase64 = imageBase64?.takeIf { it.isNotBlank() },
            active = active,
            sortOrder = sortOrder.toInt(),
            cloudManaged = true
        )
    }

    fun mergeWithCloudProducts(
        cloudProducts: List<StoreProduct>,
        categories: List<CatalogCategory> = defaultCategories
    ): List<CatalogProduct> {
        val defaultsById = products.associateBy { it.id }
        val cloudById = cloudProducts.associateBy { it.id }
        val categoriesById = categories.associateBy { it.id }

        val mergedDefaults = products.map { base ->
            val cloud = cloudById[base.id]
            val resolved = cloud?.toCatalogProduct(base, categoriesById) ?: base
            val catTitle = categoriesById[resolved.categoryId]?.title ?: resolved.categoryTitle
            resolved.copy(categoryTitle = catTitle)
        }

        val customCloud = cloudProducts
            .filter { !defaultsById.containsKey(it.id) }
            .map { it.toCatalogProduct(null, categoriesById) }

        return customCloud + mergedDefaults
    }

    fun StoreProduct.toCatalogProduct(
        fallback: CatalogProduct?,
        categoriesById: Map<String, CatalogCategory> = emptyMap()
    ): CatalogProduct {
        val catEnum = ProductCategory.fromCode(category)
        val catId = category.ifBlank { fallback?.categoryId ?: catEnum.code }
        val resolvedCat = categoriesById[catId]
        val catTitle = resolvedCat?.title ?: fallback?.categoryTitle ?: catEnum.arabicTitle
        return CatalogProduct(
            id = id,
            title = title.ifBlank { fallback?.title ?: "منتج رونق" },
            brand = brand.ifBlank { fallback?.brand ?: "رونق مصر" },
            category = catEnum,
            categoryId = catId,
            categoryTitle = catTitle,
            price = if (price > 0.0) price else (fallback?.price ?: 100.0),
            originalPrice = originalPrice,
            rating = if (rating > 0.0) rating else (fallback?.rating ?: 4.8),
            reviewCount = reviewCount.toInt(),
            badge = badge?.takeIf { it.isNotBlank() },
            description = description.ifBlank { fallback?.description ?: "" },
            highlights = highlights.ifEmpty { fallback?.highlights ?: emptyList() },
            variants = variants.ifEmpty { fallback?.variants ?: listOf("افتراضي") },
            variantSwatches = fallback?.variantSwatches ?: emptyList(),
            accentHex = fallback?.accentHex ?: resolvedCat?.accentHex ?: defaultAccentForCategory(catEnum),
            imageRes = fallback?.imageRes ?: resolvedCat?.imageRes ?: defaultDrawableForCategoryId(catId),
            imageBase64 = imageBase64?.takeIf { it.isNotBlank() },
            usageTip = usageTip.ifBlank { fallback?.usageTip ?: "" },
            featured = featured,
            active = active,
            cloudManaged = true
        )
    }

    fun findById(
        productId: String,
        catalog: List<CatalogProduct> = products
    ): CatalogProduct? = catalog.firstOrNull { it.id == productId }

    fun formatSar(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US)
        val rounded = amount.roundToInt()
        return if (kotlin.math.abs(amount - rounded) < 0.01) {
            "${formatter.format(rounded)} ج.م"
        } else {
            String.format(Locale.US, "%.2f ج.م", amount)
        }
    }
}
