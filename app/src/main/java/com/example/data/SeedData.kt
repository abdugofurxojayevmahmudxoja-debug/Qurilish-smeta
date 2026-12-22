package com.example.data

object SeedData {
    val regions: List<String> = listOf(
        "Andijon",
        "Buxoro",
        "Farg'ona",
        "Jizzax",
        "Qashqadaryo",
        "Xorazm",
        "Namangan",
        "Navoiy",
        "Samarqand",
        "Surxondaryo",
        "Sirdaryo",
        "Toshkent viloyati",
        "Toshkent shahri",
        "Qoraqalpog'iston"
    )

    val marketplaceCategories: List<Pair<String, String>> = listOf(
        "all" to "All",
        "bricks" to "Bricks (G'isht)",
        "cement" to "Cement",
        "aggregates" to "Sand & Gravel",
        "concrete_plant" to "Ready-Mix M300",
        "rebar" to "Rebar (Armatura)",
        "mortar" to "Mortar",
        "timber" to "Timber",
        "waterproofing" to "Waterproofing",
        "tiles" to "Tiles",
        "paint" to "Paint",
        "plumbing" to "Plumbing"
    )

    val specialties: List<String> = listOf(
        "Builder", "Bricklayer", "Plasterer", "Electrician", "Plumber", "Tiler", "Architect", "Designer"
    )

    val stageDefinitions: List<Pair<String, String>> = listOf(
        "S1" to "Excavation (Qazish)",
        "S2" to "Base cushion (Podushka)",
        "S3" to "Rebar & formwork",
        "S4" to "Pour (Beton quyish)",
        "S5" to "Waterproofing & backfill",
        "S6" to "Masonry (G'isht terish)",
        "S7" to "Seismic belt (Antiseysmik kamar)"
    )

    val reminderOffsets: List<String> = listOf(
        "1 day before",
        "5 hours before",
        "4 hours before",
        "3 hours before",
        "2 hours before",
        "1 hour before"
    )

    // Strictly ZERO invented prices: all demo products show priceUzs = null ([CHECK])
    val demoProducts: List<MarketProduct> = listOf(
        MarketProduct(
            id = "demo_brick_1",
            sellerId = "demo_seller_a",
            sellerName = "Demo Build Supply A",
            name = "Standard Clay Brick (250×120×65)",
            category = "bricks",
            region = "Toshkent shahri",
            unit = "pc",
            priceUzs = null,
            sourceLabel = "ikarvon.uz (Demo)",
            stockNote = "Pallet size: [VERIFY with supplier]",
            demoFlag = true
        ),
        MarketProduct(
            id = "demo_cement_1",
            sellerId = "demo_seller_b",
            sellerName = "Demo Cement Depot",
            name = "Portland Cement M400 — 50 kg bag",
            category = "cement",
            region = "Toshkent shahri",
            unit = "bag (50 kg)",
            priceUzs = null,
            sourceLabel = "prom.uz (Demo)",
            stockNote = "Bag mass [VERIFY]",
            demoFlag = true
        ),
        MarketProduct(
            id = "demo_cement_2",
            sellerId = "demo_seller_c",
            sellerName = "Demo Samarkand Materials",
            name = "Portland Cement M500 — 50 kg bag",
            category = "cement",
            region = "Samarqand",
            unit = "bag (50 kg)",
            priceUzs = null,
            sourceLabel = "uz.wert.uz (Demo)",
            stockNote = "Delivery fee [CHECK]",
            demoFlag = true
        ),
        MarketProduct(
            id = "demo_rebar_1",
            sellerId = "demo_seller_a",
            sellerName = "Demo Steel Center",
            name = "Ribbed Rebar A500C Ø12 mm",
            category = "rebar",
            region = "Toshkent viloyati",
            unit = "kg",
            priceUzs = null,
            sourceLabel = "shop.domplan.uz (Demo)",
            stockNote = "11.7 m bar length [VERIFY]",
            demoFlag = true
        ),
        MarketProduct(
            id = "demo_sand_1",
            sellerId = "demo_seller_d",
            sellerName = "Demo Quarry Dispatch",
            name = "Washed River Sand (Qum)",
            category = "aggregates",
            region = "Toshkent shahri",
            unit = "m³",
            priceUzs = null,
            sourceLabel = "ikarvon.uz (Demo)",
            stockNote = "Truck capacity [VERIFY]",
            demoFlag = true
        ),
        MarketProduct(
            id = "demo_gravel_1",
            sellerId = "demo_seller_d",
            sellerName = "Demo Quarry Dispatch",
            name = "Crushed Gravel 5–20 mm (Shag'al)",
            category = "aggregates",
            region = "Farg'ona",
            unit = "m³",
            priceUzs = null,
            sourceLabel = "prom.uz (Demo)",
            stockNote = "Minimum 1 truckload",
            demoFlag = true
        ),
        MarketProduct(
            id = "demo_m300_1",
            sellerId = "demo_seller_e",
            sellerName = "Demo Concrete Plant",
            name = "Ready-Mix Concrete M300",
            category = "concrete_plant",
            region = "Toshkent shahri",
            unit = "m³",
            priceUzs = null,
            sourceLabel = "uz.wert.uz (Demo)",
            stockNote = "Pump rental [CHECK]",
            demoFlag = true
        ),
        MarketProduct(
            id = "demo_wp_1",
            sellerId = "demo_seller_b",
            sellerName = "Demo Hydro Shield",
            name = "Bitumen Waterproofing Roll",
            category = "waterproofing",
            region = "Buxoro",
            unit = "m²",
            priceUzs = null,
            sourceLabel = "shop.domplan.uz (Demo)",
            stockNote = "Coverage norm [NORM NEEDED]",
            demoFlag = true
        ),
        MarketProduct(
            id = "demo_tile_1",
            sellerId = "demo_seller_f",
            sellerName = "Demo Ceramic House",
            name = "Porcelain Floor Tile 60×60",
            category = "tiles",
            region = "Andijon",
            unit = "m²",
            priceUzs = null,
            sourceLabel = "ikarvon.uz (Demo)",
            stockNote = "Waste buffer recommended",
            demoFlag = true
        )
    )

    val demoCraftsmen: List<CraftsmanDemo> = listOf(
        CraftsmanDemo(
            id = "demo_u1",
            name = "Demo Brigade — Masonry Team A",
            specialty = "Bricklayer",
            region = "Toshkent shahri",
            rating = 4.9,
            completedJobs = 24,
            tier = MemberTier.GOLD,
            mapX = 0.62f,
            mapY = 0.36f,
            education = "Architectural College (Demo)",
            portfolioSummary = "1-story & 2-story brick houses in Chilonzor & Yunusobod (Demo)"
        ),
        CraftsmanDemo(
            id = "demo_u2",
            name = "Demo Specialist — Foundation Crew",
            specialty = "Builder",
            region = "Toshkent viloyati",
            rating = 4.7,
            completedJobs = 16,
            tier = MemberTier.SILVER,
            mapX = 0.45f,
            mapY = 0.52f,
            education = "Civil Engineering Cert. (Demo)",
            portfolioSummary = "Monolithic strip footings, rebar cages & seismic belts (Demo)"
        ),
        CraftsmanDemo(
            id = "demo_u3",
            name = "Demo Studio — Residential Architect",
            specialty = "Architect",
            region = "Samarqand",
            rating = 4.8,
            completedJobs = 19,
            tier = MemberTier.GOLD,
            mapX = 0.28f,
            mapY = 0.64f,
            education = "M.Arch Residential Planning (Demo)",
            portfolioSummary = "Floor plan zoning, lighting & KMK compliance review (Demo)"
        ),
        CraftsmanDemo(
            id = "demo_u4",
            name = "Demo Team — MEP & Electrical",
            specialty = "Electrician",
            region = "Farg'ona",
            rating = 4.5,
            completedJobs = 11,
            tier = MemberTier.STANDARD,
            mapX = 0.78f,
            mapY = 0.48f,
            education = "Safety & Wiring License (Demo)",
            portfolioSummary = "Full house wiring, distribution panels & grounding (Demo)"
        ),
        CraftsmanDemo(
            id = "demo_u5",
            name = "Demo Master — Finishing & Plaster",
            specialty = "Plasterer",
            region = "Buxoro",
            rating = 4.6,
            completedJobs = 14,
            tier = MemberTier.SILVER,
            mapX = 0.22f,
            mapY = 0.34f,
            education = "Craft Guild Certificate (Demo)",
            portfolioSummary = "Laser-leveled plaster, putty & facade cladding (Demo)"
        )
    )

    val demoListings: List<JobListing> = listOf(
        JobListing(
            id = "demo_l1",
            authorId = "demo_owner_1",
            authorName = "Demo Homeowner — Sergeli",
            authorRole = "client",
            listingType = "project_request",
            title = "[Demo] 180 m² 1.5-brick wall masonry needed",
            description = "Looking for verified bricklayers for a 1-story 120 m² brick house. Materials calculated via Qurilish Smeta BOQ (28,350 pcs +5% waste). Start date: [CHECK].",
            region = "Toshkent shahri",
            stageNeeded = "S6 Masonry",
            budgetNote = "[CHECK — Negotiable]",
            status = "open"
        ),
        JobListing(
            id = "demo_l2",
            authorId = "demo_comp_1",
            authorName = "Demo Construction Co.",
            authorRole = "company",
            listingType = "company_showcase",
            title = "[Demo] Turnkey M300 Strip Foundation & Seismic Belt",
            description = "Full crew with formwork, rebar bending, and concrete vibration. Every stage documented with daily Live Tracker photos and tape-measure verification.",
            region = "Toshkent viloyati",
            stageNeeded = "S1–S4 Foundation",
            budgetNote = "[CHECK — Per m³ quote]",
            status = "open"
        )
    )

    val defaultTrackingStages: List<TrackingStageRecord> = listOf(
        TrackingStageRecord("S1", "", "demo_120m2", "S1", 100, "done", "Demo: Trench width/depth tape photo uploaded", 62.0, 63.5, "Done"),
        TrackingStageRecord("S2", "", "demo_120m2", "S2", 100, "done", "Demo: Sand-gravel delivery receipt attached", 18.0, 18.4, "Done"),
        TrackingStageRecord("S3", "", "demo_120m2", "S3", 65, "in_progress", "", 1420.0, 1590.0, "2 days"),
        TrackingStageRecord("S4", "", "demo_120m2", "S4", 0, "not_started", "", 47.25, null, "Pending S3"),
        TrackingStageRecord("S5", "", "demo_120m2", "S5", 0, "not_started", "", 52.0, null, "Pending S4"),
        TrackingStageRecord("S6", "", "demo_120m2", "S6", 0, "not_started", "", 28350.0, null, "Pending S5"),
        TrackingStageRecord("S7", "", "demo_120m2", "S7", 0, "not_started", "", 9.2, null, "Pending S6")
    )

    val demoChatMessages: List<ChatMessageLocal> = listOf(
        ChatMessageLocal(
            id = "m1",
            author = "Demo Brigade A",
            roleLabel = "Usta • Verified",
            text = "Daily Report: S1 excavation complete. Soil looks firm. Uploaded tape-measure photo for approval before S2 cushion.",
            timeLabel = "09:40",
            dailyReport = true,
            stageCode = "S1",
            progressPct = 100
        ),
        ChatMessageLocal(
            id = "m2",
            author = "Demo Brigade A",
            roleLabel = "Usta • Verified",
            text = "Daily Report: S3 rebar cage 65% tied. Used ~1,590 kg so far — slightly above estimate, please check stirrup spacing variance.",
            timeLabel = "16:15",
            dailyReport = true,
            stageCode = "S3",
            progressPct = 65
        )
    )
}
