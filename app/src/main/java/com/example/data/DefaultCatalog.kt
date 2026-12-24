package com.example.data

object DefaultCatalog {

    const val ADMIN_EMAIL = "akhan96252100@gmail.com"

    val budaunAreas: List<String> = listOf(
        "Civil Lines",
        "Indira Chowk",
        "Station Road",
        "Jawaharpuri",
        "Nehru Chowk",
        "Avas Vikas Colony",
        "Budaun City Center",
        "Ujhani",
        "Sahaswan",
        "Dataganj",
        "Bisauli",
        "Kakrala",
        "Bilsi",
        "Wazirganj",
        "Shekhupur"
    )

    val timeSlots: List<String> = listOf(
        "08:00 AM - 10:00 AM",
        "10:00 AM - 12:00 PM",
        "12:00 PM - 02:00 PM",
        "02:00 PM - 04:00 PM",
        "04:00 PM - 06:00 PM",
        "06:00 PM - 08:00 PM"
    )

    val idDocTypes: List<String> = listOf(
        "Aadhaar Card",
        "PAN Card",
        "Driving Licence",
        "Voter ID"
    )

    val categories: List<ServiceCategory> = listOf(
        ServiceCategory(id = "car_mechanic", nameHi = "कार मैकेनिक", nameEn = "Car Mechanic at Home", iconKey = "car_repair", sortOrder = 1L),
        ServiceCategory(id = "car_ac", nameHi = "कार एसी रिपेयर", nameEn = "Car AC Check & Repair", iconKey = "ac_unit", sortOrder = 2L),
        ServiceCategory(id = "car_detailing", nameHi = "कार डिटेलिंग", nameEn = "Car Detailing", iconKey = "auto_awesome", sortOrder = 3L),
        ServiceCategory(id = "car_washing", nameHi = "कार वॉशिंग", nameEn = "Car Washing", iconKey = "local_car_wash", sortOrder = 4L),
        ServiceCategory(id = "car_battery", nameHi = "कार बैटरी व इलेक्ट्रिकल", nameEn = "Car Battery & Electrical", iconKey = "battery_charging", sortOrder = 5L),
        ServiceCategory(id = "bike_mechanic", nameHi = "बाइक मैकेनिक", nameEn = "Bike Mechanic at Home", iconKey = "two_wheeler", sortOrder = 6L),
        ServiceCategory(id = "bike_servicing", nameHi = "बाइक सर्विसिंग", nameEn = "Bike Servicing", iconKey = "two_wheeler", sortOrder = 7L),
        ServiceCategory(id = "plumbing", nameHi = "प्लंबिंग सेवा", nameEn = "Plumbing Services", iconKey = "plumbing", sortOrder = 8L),
        ServiceCategory(id = "electrician", nameHi = "इलेक्ट्रीशियन", nameEn = "Electrician Services", iconKey = "electrical_services", sortOrder = 9L),
        ServiceCategory(id = "home_cleaning", nameHi = "होम क्लीनिंग", nameEn = "Home Cleaning", iconKey = "cleaning_services", sortOrder = 10L),
        ServiceCategory(id = "ro_service", nameHi = "आरओ सर्विस", nameEn = "RO Service", iconKey = "water_drop", sortOrder = 11L),
        ServiceCategory(id = "refrigerator_repair", nameHi = "फ्रिज रिपेयर", nameEn = "Refrigerator Repair", iconKey = "kitchen", sortOrder = 12L),
        ServiceCategory(id = "washing_machine_repair", nameHi = "वॉशिंग मशीन रिपेयर", nameEn = "Washing Machine Repair", iconKey = "local_laundry_service", sortOrder = 13L),
        ServiceCategory(id = "other_home", nameHi = "अन्य होम सेवाएं", nameEn = "Other Home Services", iconKey = "home_repair_service", sortOrder = 14L)
    )

    val services: List<ServiceItem> = listOf(
        ServiceItem(
            id = "svc_car_tune",
            categoryId = "car_mechanic",
            titleHi = "कार सामान्य सर्विस व जांच",
            titleEn = "General Car Service & Inspection",
            descriptionHi = "इंजन ऑयल जांच, ब्रेक पैड, कूलेंट और 25-पॉइंट डोरस्टेप चेकअप।",
            descriptionEn = "Engine oil check, brake pads, coolant, and 25-point doorstep inspection.",
            basePrice = 999.0,
            discountPercent = 10.0,
            durationLabel = "60-90 min",
            popular = true
        ),
        ServiceItem(
            id = "svc_car_breakdown",
            categoryId = "car_mechanic",
            titleHi = "कार ब्रेकडाउन सहायता",
            titleEn = "Car Breakdown Assistance",
            descriptionHi = "गाड़ी बंद होने पर घर या सड़क पर तुरंत मैकेनिक सहायता।",
            descriptionEn = "On-spot mechanic troubleshooting at home or roadside in Budaun.",
            basePrice = 499.0,
            discountPercent = 0.0,
            durationLabel = "45 min",
            popular = false
        ),
        ServiceItem(
            id = "svc_car_ac_gas",
            categoryId = "car_ac",
            titleHi = "कार एसी गैस रिफिल व कूलिंग जांच",
            titleEn = "Car AC Gas Refill & Cooling Check",
            descriptionHi = "लीक टेस्ट, गैस टॉप-अप और एयर फिल्टर सफाई घर पर।",
            descriptionEn = "Leak test, AC gas refill, and cabin filter cleaning at home.",
            basePrice = 1299.0,
            discountPercent = 8.0,
            durationLabel = "60 min",
            popular = true
        ),
        ServiceItem(
            id = "svc_car_detail_int",
            categoryId = "car_detailing",
            titleHi = "इंटीरियर डीप डिटेलिंग",
            titleEn = "Interior Deep Detailing",
            descriptionHi = "सीट शैंपू, डैशबोर्ड पॉलिश, वैक्यूम और सॅनिटाइजेशन।",
            descriptionEn = "Seat shampoo, dashboard conditioning, deep vacuum, and sanitizing.",
            basePrice = 1499.0,
            discountPercent = 12.0,
            durationLabel = "2-3 hrs",
            popular = false
        ),
        ServiceItem(
            id = "svc_car_wash_foam",
            categoryId = "car_washing",
            titleHi = "डोरस्टेप फोम कार वॉश",
            titleEn = "Doorstep Foam Car Wash",
            descriptionHi = "एक्सटीरियर फोम वॉश, टायर ड्रेसिंग और इंटीरियर वैक्यूम।",
            descriptionEn = "Exterior foam wash, tyre dressing, and quick interior vacuum.",
            basePrice = 349.0,
            discountPercent = 5.0,
            durationLabel = "45 min",
            popular = true
        ),
        ServiceItem(
            id = "svc_car_battery",
            categoryId = "car_battery",
            titleHi = "कार बैटरी जंपस्टार्ट / जांच",
            titleEn = "Car Battery Jumpstart & Health Check",
            descriptionHi = "वोल्टेज जांच, अल्टरनेटर टेस्ट, जंपस्टार्ट और वायरिंग चेक।",
            descriptionEn = "Voltage test, alternator check, jumpstart, and basic wiring inspection.",
            basePrice = 399.0,
            discountPercent = 0.0,
            durationLabel = "30-45 min",
            popular = false
        ),
        ServiceItem(
            id = "svc_bike_service",
            categoryId = "bike_mechanic",
            titleHi = "बाइक फुल सर्विस (घर पर)",
            titleEn = "Complete Bike Service at Home",
            descriptionHi = "ऑयल चेंज, चेन लुब्रिकेशन, क्लच/ब्रेक ट्यूनिंग और वॉश।",
            descriptionEn = "Oil change, chain lube, brake/clutch tuning, and general checkup.",
            basePrice = 449.0,
            discountPercent = 10.0,
            durationLabel = "60 min",
            popular = true
        ),
        ServiceItem(
            id = "svc_plumbing_leak",
            categoryId = "plumbing",
            titleHi = "नल / पाइप लीकेज मरम्मत",
            titleEn = "Tap & Pipe Leakage Repair",
            descriptionHi = "बाथरूम/किचन नल बदलना, सील रिपेयर और ड्रेन अनब्लॉक।",
            descriptionEn = "Tap replacement, seal fixing, and kitchen/bath drain unblocking.",
            basePrice = 249.0,
            discountPercent = 0.0,
            durationLabel = "30-45 min",
            popular = true
        ),
        ServiceItem(
            id = "svc_electrician_visit",
            categoryId = "electrician",
            titleHi = "इलेक्ट्रीशियन विजिट व फॉल्ट चेक",
            titleEn = "Electrician Visit & Fault Repair",
            descriptionHi = "स्विचबोर्ड, एमसीबी, पंखा, लाइट और वायरिंग की सुरक्षित मरम्मत।",
            descriptionEn = "Switchboard, MCB, ceiling fan, lighting, and wiring safety repair.",
            basePrice = 229.0,
            discountPercent = 0.0,
            durationLabel = "30-60 min",
            popular = true
        ),
        ServiceItem(
            id = "svc_home_deep_clean",
            categoryId = "home_cleaning",
            titleHi = "2BHK होम डीप क्लीनिंग",
            titleEn = "2BHK Home Deep Cleaning",
            descriptionHi = "फर्श स्क्रबिंग, किचन, बाथरूम और खिड़की-दरवाजे की गहरी सफाई।",
            descriptionEn = "Floor scrubbing, kitchen degreasing, washroom sanitizing, and dusting.",
            basePrice = 1899.0,
            discountPercent = 15.0,
            durationLabel = "3-4 hrs",
            popular = false
        ),
        ServiceItem(
            id = "svc_ro_filter",
            categoryId = "ro_service",
            titleHi = "RO सर्विस व फिल्टर जांच",
            titleEn = "RO Routine Service & TDS Check",
            descriptionHi = "टीडीएस जांच, मेम्ब्रेन चेक और फिल्टर सफाई।",
            descriptionEn = "TDS calibration, membrane health check, and filter cleaning.",
            basePrice = 349.0,
            discountPercent = 5.0,
            durationLabel = "45 min",
            popular = true
        ),
        ServiceItem(
            id = "svc_bike_tuneup",
            categoryId = "bike_servicing",
            titleHi = "बाइक इंजन ऑयल व ट्यूनिंग",
            titleEn = "Bike Engine Oil & Full Tune-Up",
            descriptionHi = "इंजन ऑयल बदलाव, एयर फिल्टर, प्लग और ब्रेक चेक।",
            descriptionEn = "Engine oil change, air filter clean, spark plug & brake tune-up.",
            basePrice = 399.0,
            discountPercent = 5.0,
            durationLabel = "45 min",
            popular = false
        ),
        ServiceItem(
            id = "svc_fridge_repair",
            categoryId = "refrigerator_repair",
            titleHi = "फ्रिज कूलिंग जांच व रिपेयर",
            titleEn = "Refrigerator Cooling Check & Repair",
            descriptionHi = "सिंगल/डबल डोर फ्रिज, कंप्रेसर, गैस और थर्मोस्टेट जांच।",
            descriptionEn = "Single/double door fridge check, thermostat, and cooling repair.",
            basePrice = 349.0,
            discountPercent = 0.0,
            durationLabel = "45-60 min",
            popular = true
        ),
        ServiceItem(
            id = "svc_wm_repair",
            categoryId = "washing_machine_repair",
            titleHi = "वॉशिंग मशीन रिपेयर व सर्विस",
            titleEn = "Washing Machine Repair & Service",
            descriptionHi = "टॉप/फ्रंट लोड ड्रम, स्पिन, ड्रेन और मोटर फॉल्ट जांच।",
            descriptionEn = "Top/front load drum, spin, drain pump, and motor diagnostics.",
            basePrice = 329.0,
            discountPercent = 0.0,
            durationLabel = "45-60 min",
            popular = false
        ),
        ServiceItem(
            id = "svc_other_general",
            categoryId = "other_home",
            titleHi = "अन्य होम रिपेयर विजिट",
            titleEn = "General Handyman & Home Visit",
            descriptionHi = "फर्नीचर फिटिंग, पर्दा रॉड, ताला या छोटे घरेलू काम।",
            descriptionEn = "Curtain rod fitting, locks, minor carpentry, and general repairs.",
            basePrice = 249.0,
            discountPercent = 0.0,
            durationLabel = "45 min",
            popular = false
        )
    )

    val offers: List<OfferBanner> = listOf(
        OfferBanner(
            id = "offer_budaun_welcome",
            titleHi = "बदायूँ में घर बैठे सेवा!",
            titleEn = "Doorstep Service Across Budaun!",
            subtitleHi = "सत्यापित लोकल प्रोफेशनल्स • नकद या यूपीआई से सुरक्षित भुगतान",
            subtitleEn = "Verified local professionals • Pay securely via Cash or UPI",
            couponCode = "BUDAUN",
            discountPercent = 10.0,
            active = true
        ),
        OfferBanner(
            id = "offer_car_combo",
            titleHi = "कार वॉश + AC चेक कॉम्बो",
            titleEn = "Car Wash & AC Check Special",
            subtitleHi = "डोरस्टेप कार डिटेलिंग व कूलिंग सेवा पर सीधी छूट",
            subtitleEn = "Save more on doorstep car care & cooling checkups",
            couponCode = "CARCARE",
            discountPercent = 12.0,
            active = true
        )
    )
}
