package com.example.data.model

data class UzbekistanRegion(
    val id: String,
    val name: String,
    val shortName: String,
    val districts: List<String>
)

object UzbekistanRegions {
    const val CUSTOM_DISTRICT_OPTION = "Boshqa / Yangi joy kiritish"

    val all: List<UzbekistanRegion> = listOf(
        UzbekistanRegion(
            id = "toshkent_vil",
            name = "Toshkent viloyati",
            shortName = "Toshkent vil.",
            districts = listOf(
                "Chirchiq sh.", "Olmaliq sh.", "Angren sh.", "Bekobod sh.", "Yangiyo'l sh.",
                "Nurafshon sh.", "Qibray tumani", "Bo'stonliq tumani", "Zangiota tumani",
                "Parkent tumani", "O'rta Chirchiq", "Yuqori Chirchiq", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "toshkent_sh",
            name = "Toshkent shahri",
            shortName = "Toshkent sh.",
            districts = listOf(
                "Chilonzor", "Yunusobod", "Mirzo Ulug'bek", "Yakkasaroy", "Sergeli",
                "Shayxontohur", "Olmazor", "Uchtepa", "Yashnobod", "Bektemir", "Mirobod",
                "Yangihayot", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "sirdaryo",
            name = "Sirdaryo viloyati",
            shortName = "Sirdaryo",
            districts = listOf(
                "Guliston sh.", "Yangiyer sh.", "Shirin sh.", "Sirdaryo tumani",
                "Boyovut tumani", "Mirzaobod tumani", "Sayxunobod tumani", "Xovos tumani",
                "Sardoba tumani", "Oqoltin tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "samarqand",
            name = "Samarqand viloyati",
            shortName = "Samarqand",
            districts = listOf(
                "Samarqand sh.", "Urgut tumani", "Kattaqo'rg'on sh.", "Pastdarg'om tumani",
                "Bulung'ur tumani", "Jomboy tumani", "Payariq tumani", "Oqdaryo tumani",
                "Narpay tumani", "Ishtixon tumani", "Toyloq tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "jizzax",
            name = "Jizzax viloyati",
            shortName = "Jizzax",
            districts = listOf(
                "Jizzax sh.", "Zomin tumani", "G'allaorol tumani", "Do'stlik tumani",
                "Paxtakor tumani", "Zarbdor tumani", "Baxmal tumani", "Forish tumani",
                CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "fargona",
            name = "Farg'ona viloyati",
            shortName = "Farg'ona",
            districts = listOf(
                "Farg'ona sh.", "Marg'ilon sh.", "Qo'qon sh.", "Quvasoy sh.",
                "Oltiariq tumani", "Rishton tumani", "Beshariq tumani", "Bog'dod tumani",
                "Uchko'prik tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "andijon",
            name = "Andijon viloyati",
            shortName = "Andijon",
            districts = listOf(
                "Andijon sh.", "Asaka tumani", "Shahrixon tumani", "Xonobod sh.",
                "Baliqchi tumani", "Xo'jaobod tumani", "Qo'rg'ontepa tumani",
                "Oltinko'l tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "namangan",
            name = "Namangan viloyati",
            shortName = "Namangan",
            districts = listOf(
                "Namangan sh.", "Chust tumani", "Pop tumani", "Chortoq tumani",
                "Uchqo'rg'on tumani", "To'raqo'rg'on tumani", "Kosonsoy tumani",
                CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "buxoro",
            name = "Buxoro viloyati",
            shortName = "Buxoro",
            districts = listOf(
                "Buxoro sh.", "G'ijduvon tumani", "Kogon sh.", "Qorako'l tumani",
                "Vobkent tumani", "Romitan tumani", "Jondor tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "navoiy",
            name = "Navoiy viloyati",
            shortName = "Navoiy",
            districts = listOf(
                "Navoiy sh.", "Zarafshon sh.", "Karmana tumani", "Qiziltepa tumani",
                "Xatirchi tumani", "Nurota tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "qashqadaryo",
            name = "Qashqadaryo viloyati",
            shortName = "Qashqadaryo",
            districts = listOf(
                "Qarshi sh.", "Shahrisabz sh.", "Kitob tumani", "G'uzor tumani",
                "Koson tumani", "Chiroqchi tumani", "Muborak tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "surxondaryo",
            name = "Surxondaryo viloyati",
            shortName = "Surxondaryo",
            districts = listOf(
                "Termiz sh.", "Denov tumani", "Sherobod tumani", "Boysun tumani",
                "Jarqo'rg'on tumani", "Qumqo'rg'on tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "xorazm",
            name = "Xorazm viloyati",
            shortName = "Xorazm",
            districts = listOf(
                "Urganch sh.", "Xiva sh.", "Xazorasp tumani", "Gurlan tumani",
                "Shovot tumani", "Xonqa tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "qoraqalpogiston",
            name = "Qoraqalpog'iston Resp.",
            shortName = "Qoraqalpog'iston",
            districts = listOf(
                "Nukus sh.", "Qo'ng'irot tumani", "Beruniy tumani", "To'rtko'l tumani",
                "Xo'jayli tumani", "Chimboy tumani", CUSTOM_DISTRICT_OPTION
            )
        ),
        UzbekistanRegion(
            id = "boshqa",
            name = "Yangi / Boshqa hudud",
            shortName = "Yangi hudud",
            districts = listOf(CUSTOM_DISTRICT_OPTION)
        )
    )

    fun byId(id: String): UzbekistanRegion =
        all.firstOrNull { it.id == id } ?: all.first()
}
