package com.systemforge.cleaner.data

import com.systemforge.cleaner.data.model.DebloatCategory
import com.systemforge.cleaner.data.model.DebloatPackage
import com.systemforge.cleaner.data.model.RiskLevel

/**
 * Встроенная база безопасного деблоата.
 *
 * Пакеты сгруппированы по категориям и уровню риска:
 *  - SAFE    — реклама, телеметрия, встроенные «чистильщики», необязательный софт;
 *  - CAUTION — удаление возможно, но отключает часть функций оболочки/аккаунта;
 *  - UNSAFE  — системные компоненты, которые приложение не разрешает удалять.
 *
 * Список составлен на основе открытой базы UAD (Universal Android Debloater)
 * и практики деблоата MIUI/HyperOS, ColorOS/Realme UI, One UI, EMUI, OriginOS.
 */
object DebloatCatalog {

    private fun p(
        packageName: String,
        title: String,
        category: DebloatCategory,
        risk: RiskLevel,
        description: String
    ) = DebloatPackage(packageName, title, category, risk, description)

    private val ADS = DebloatCategory.ADS
    private val TELEMETRY = DebloatCategory.TELEMETRY
    private val CLEANERS = DebloatCategory.CLEANERS
    private val OEM = DebloatCategory.OEM_BLOAT
    private val PREINSTALLED = DebloatCategory.PREINSTALLED
    private val GOOGLE = DebloatCategory.GOOGLE
    private val DAEMONS = DebloatCategory.DAEMONS
    private val CORE = DebloatCategory.CORE

    private val SAFE = RiskLevel.SAFE
    private val CAUTION = RiskLevel.CAUTION
    private val UNSAFE = RiskLevel.UNSAFE

    val packages: List<DebloatPackage> = listOf(

        // ───────────────────────────── Реклама и трекеры ─────────────────────────────

        p(
            "com.miui.msa.global", "MSA (реклама MIUI)", ADS, SAFE,
            "Главный рекламный модуль MIUI/HyperOS: анализирует поведение пользователя и показывает рекламу в системных приложениях. Безопасно удаляется для пользователя 0, системная реклама исчезает."
        ),
        p(
            "com.miui.systemAdSolution", "System Ad Solution", ADS, SAFE,
            "Второй рекламный модуль Xiaomi (реклама в Проводнике, Музыке, Теме и других системных приложениях). Безопасно удалить — на работу системы не влияет."
        ),
        p(
            "com.mi.android.globalminusscreen", "App Vault (лента MIUI)", ADS, SAFE,
            "Экран «Минус один» с новостями, рекламой и виджетами. Безопасно удалить, если не пользуетесь лентой."
        ),
        p(
            "com.mi.android.globalpersonalassistant", "MI Personal Assistant", ADS, SAFE,
            "Ассистент ленты App Vault, дублирующий рекламно-новостной экран. Безопасно удалить вместе с App Vault."
        ),
        p(
            "com.mi.globalTrendNews", "Trend News (Xiaomi)", ADS, SAFE,
            "Служба новостных рекомендаций Xiaomi для ленты. Практической пользы не несёт, безопасно удалить."
        ),
        p(
            "com.miui.hybrid", "Quick Apps (Xiaomi)", ADS, SAFE,
            "Платформа «быстрых приложений» Xiaomi: показывает рекламу и собирает статистику использования. Безопасно удалить."
        ),
        p(
            "com.miui.hybrid.accessory", "Quick Apps Accessory", ADS, SAFE,
            "Дополнение к Quick Apps (аксессуары и виджеты быстрых приложений). Удаляется вместе с com.miui.hybrid."
        ),
        p(
            "com.miui.videoplayer", "Mi Video", ADS, SAFE,
            "Встроенный видеоплеер Xiaomi с рекламой и трекерами. Безопасно удалить, если пользуетесь другим плеером."
        ),
        p(
            "com.miui.video", "Mi Video (вариант пакета)", ADS, SAFE,
            "Альтернативное имя пакета Mi Video с рекламой и аналитикой. Безопасно удалить, если он установлен на устройстве."
        ),
        p(
            "com.miui.player", "Mi Music", ADS, SAFE,
            "Музыкальный плеер Xiaomi с рекламой и сетевыми рекомендациями. Безопасно удалить, если не пользуетесь им."
        ),
        p(
            "com.mi.globalbrowser", "Mi Browser", ADS, SAFE,
            "Браузер Xiaomi с рекламой и сбором истории просмотров. Безопасно удалить, если установлен другой браузер."
        ),
        p(
            "com.oplus.commercial", "Oplus Commercial (реклама)", ADS, SAFE,
            "Служба показа рекламы на экране блокировки, в карусели обоев и поиске Glance на Realme/OPPO/OnePlus. Безопасно удалить."
        ),
        p(
            "com.heytap.pictorial", "Lock Screen Magazine", ADS, SAFE,
            "«Журнал обоев» на экране блокировки Realme/OPPO с рекламой и сетевыми рекомендациями. Безопасно удалить."
        ),
        p(
            "com.heytap.browser", "HeyTap Browser", ADS, SAFE,
            "Браузер Realme/OPPO с рекламой и трекерами. Безопасно удалить, если есть другой браузер."
        ),
        p(
            "com.nearme.browser", "Nearme Browser (ColorOS)", ADS, SAFE,
            "Старое имя браузера OPPO/Realme, встречается на более ранних прошивках. Безопасно удалить при наличии другого браузера."
        ),
        p(
            "com.nearme.gamecenter", "Game Center (Realme/OPPO)", ADS, SAFE,
            "Игровой центр с рекомендациями и трекерами. На запуск игр не влияет, безопасно удалить."
        ),
        p(
            "com.nearme.instant.platform", "Quick Apps (ColorOS)", ADS, SAFE,
            "Платформа быстрых приложений Realme/OPPO с рекламой и трекингом. Безопасно удалить."
        ),
        p(
            "com.samsung.android.app.spage", "Samsung Free", ADS, SAFE,
            "Новостная лента Samsung Free (ранее Bixby Home) с рекомендациями и рекламой. Безопасно удалить."
        ),
        p(
            "com.samsung.android.app.social", "Samsung Members", ADS, SAFE,
            "Приложение сообщества и поддержки Samsung с уведомлениями и сбором статистики. Безопасно удалить, если не обращаетесь в поддержку."
        ),
        p(
            "com.huawei.intelligent", "Huawei Assistant", ADS, SAFE,
            "Лента рекомендаций и shopping-предложений Huawei. Безопасно удалить."
        ),
        p(
            "com.huawei.hwsearch", "Petal Search", ADS, SAFE,
            "Поисковик и виджет Petal Search с рекомендациями. Безопасно удалить."
        ),
        p(
            "com.huawei.magazine", "Magazine Unlock", ADS, SAFE,
            "«Журнал обоев» экрана блокировки Huawei с рекламой и сетевыми загрузками. Безопасно удалить."
        ),
        p(
            "com.vivo.cota", "vivo COTA", ADS, SAFE,
            "Служба рекомендаций и логов vivo, показывает промо-контент. Безопасно удалить."
        ),
        p(
            "com.vivo.magazine", "vivo Lockscreen Poster", ADS, SAFE,
            "Плакаты и реклама на экране блокировки vivo. Безопасно удалить."
        ),
        p(
            "com.transsion.magazineservice.xos", "XOS Magazine Lockscreen", ADS, SAFE,
            "Рекламно-новостная лента на экране блокировки Tecno/Infinix/itel (XOS). Безопасно удалить."
        ),
        p(
            "com.transsion.magazineservice.hios", "HiOS Magazine Service", ADS, SAFE,
            "Новости, игры и обои на экране блокировки HiOS. Безопасно удалить."
        ),
        p(
            "com.google.android.adservices.api", "Android AdServices", ADS, SAFE,
            "Модуль Privacy Sandbox для рекламных идентификаторов и персонализации (Android 13+). На обычные приложения не влияет, можно удалить."
        ),
        p(
            "com.android.adservices.api", "AdServices (AOSP)", ADS, SAFE,
            "AOSP-вариант модуля рекламных сервисов Privacy Sandbox. Безопасно удалить для пользователя 0."
        ),
        p(
            "com.android.ext.adservices.api", "AdServices Ext", ADS, SAFE,
            "Дополнительный компонент AdServices (Android 14+). Безопасно удалить."
        ),
        p(
            "com.google.android.ondevicepersonalization.services", "OnDevicePersonalization", ADS, SAFE,
            "Сервис персонализации рекламы и контента на устройстве. Безопасно удалить, если не нужны рекомендации."
        ),

        // ───────────────────────────── Аналитика и телеметрия ─────────────────────────────

        p(
            "com.miui.analytics", "Xiaomi Analytics", TELEMETRY, SAFE,
            "Служба аналитики Xiaomi: собирает статистику использования и может получать конфигурацию с серверов. Безопасно удалить."
        ),
        p(
            "com.miui.misightservice", "MiSight Service", TELEMETRY, SAFE,
            "Сбор телеметрии и диагностики Xiaomi. Безопасно удалить."
        ),
        p(
            "com.miui.spock", "Spock (аналитика Xiaomi)", TELEMETRY, SAFE,
            "Фоновая аналитика с отправкой идентификаторов на серверы Xiaomi. Безопасно удалить."
        ),
        p(
            "com.miui.klo.bugreport", "KLO Bugreport", TELEMETRY, SAFE,
            "Сбор и отправка отчётов об ошибках в Xiaomi. Безопасно удалить."
        ),
        p(
            "com.miui.bugreport", "Mi Feedback", TELEMETRY, SAFE,
            "Отправка баг-репортов и отзывов разработчикам MIUI. Безопасно удалить."
        ),
        p(
            "com.miui.miservice", "Services & Feedback (Xiaomi)", TELEMETRY, SAFE,
            "Служба отзывов и сбора данных Xiaomi с широким набором разрешений. Безопасно удалить."
        ),
        p(
            "com.xiaomi.metoknlp", "Metok NLP (Xiaomi)", TELEMETRY, SAFE,
            "Сетевой провайдер геолокации Xiaomi с аналитикой, ориентирован в основном на Китай. Безопасно удалить."
        ),
        p(
            "com.xiaomi.location.fused", "Xiaomi Fused Location", TELEMETRY, SAFE,
            "Гибридная геолокация Xiaomi с рекламными и аналитическими модулями. Штатная геолокация Android продолжает работать; безопасно удалить."
        ),
        p(
            "com.xiaomi.mircs", "Mi RCS", TELEMETRY, SAFE,
            "Скрытый сервис RCS-сообщений Xiaomi, не используется в большинстве регионов. Безопасно удалить."
        ),
        p(
            "com.xiaomi.mtb", "Rueban (MTB)", TELEMETRY, SAFE,
            "Скрытые отладочные инструменты baseband, недоступные обычному пользователю. Безопасно удалить."
        ),
        p(
            "com.xiaomi.aon", "Xiaomi Always-on", TELEMETRY, SAFE,
            "Служба «always-on» с аналитикой и доступом к геолокации; для работы Always-On Display не требуется. Безопасно удалить."
        ),
        p(
            "com.xiaomi.touchservice", "Xiaomi Touch Service", TELEMETRY, SAFE,
            "Служба, собирающая аналитику касаний; на работу сенсора не влияет. Безопасно удалить."
        ),
        p(
            "com.xiaomi.security.onetrack", "Security OneTrack", TELEMETRY, SAFE,
            "Аналитика приложения безопасности Xiaomi. Безопасно удалить."
        ),
        p(
            "com.nearme.statistics.rom", "User Experience Program (OPPO)", TELEMETRY, SAFE,
            "Сбор пользовательских данных Realme/OPPO и отправка на серверы. Безопасно удалить; может отключиться часть поисковых подсказок."
        ),
        p(
            "com.oplus.statistics.rom", "User Experience Program (Oplus)", TELEMETRY, SAFE,
            "Интрузивная телеметрия Realme/OPPO/OnePlus, работающая с момента загрузки. Безопасно удалить."
        ),
        p(
            "com.oplus.onetrace", "OneTrace", TELEMETRY, SAFE,
            "Компонент сбора логов и трассировки для обратной связи. Безопасно удалить."
        ),
        p(
            "com.oplus.olc", "OLC Logger", TELEMETRY, SAFE,
            "Системный логгер Oplus. Безопасно удалить."
        ),
        p(
            "com.oplus.lfeh", "Oplus LFEH Logger", TELEMETRY, SAFE,
            "Служба логирования Oplus. Безопасно удалить."
        ),
        p(
            "com.oplus.logkit", "Oplus LogKit", TELEMETRY, SAFE,
            "Сбор логов и баг-репортов для Oplus. Безопасно удалить."
        ),
        p(
            "com.coloros.logkit", "ColorOS LogKit", TELEMETRY, SAFE,
            "Диагностические логи ColorOS (меню по коду *#800#). Безопасно удалить."
        ),
        p(
            "com.coloros.sauhelper", "SAU Helper", TELEMETRY, SAFE,
            "Служба статистики и логов OPPO. Безопасно удалить."
        ),
        p(
            "com.coloros.feedback", "ColorOS Feedback", TELEMETRY, SAFE,
            "Отправка отзывов и логов в OPPO. Безопасно удалить."
        ),
        p(
            "com.oplus.crashbox", "Oplus CrashBox", TELEMETRY, SAFE,
            "Сбор и отправка отчётов о сбоях разработчикам. Безопасно удалить."
        ),
        p(
            "com.oplus.qualityprotect", "QualityProtect", TELEMETRY, SAFE,
            "Логи использования системы и приложений. Безопасно удалить."
        ),
        p(
            "com.oplus.powermonitor", "Oplus Power Monitor", TELEMETRY, SAFE,
            "Логирование температуры и энергопотребления. Безопасно удалить."
        ),
        p(
            "com.oplus.interconnectcollectkit", "Interconnect Collect Kit", TELEMETRY, SAFE,
            "Сбор системных логов для меж устройственного взаимодействия. Безопасно удалить."
        ),
        p(
            "com.oplus.metis", "Metis (User Behavior)", TELEMETRY, CAUTION,
            "Скрытый сбор истории поведения пользователя. Удаление может отключить Live Alerts (живые уведомления); удаляйте, только если они не нужны."
        ),
        p(
            "com.oplus.ocs", "OpenCapabilityService", TELEMETRY, SAFE,
            "Служба идентификаторов и открытых возможностей Oplus (в основном для Китая). Безопасно удалить."
        ),
        p(
            "com.oplus.appdetail", "App Detail / Secure Install", TELEMETRY, CAUTION,
            "Проверка безопасности при установке приложений. Удаление убирает часть проверок — безопасность установки придётся обеспечивать самостоятельно."
        ),
        p(
            "com.samsung.android.knox.analytics.uploader", "Knox Analytics Uploader", TELEMETRY, SAFE,
            "Отправка аналитики Knox на серверы Samsung. Безопасно удалить."
        ),
        p(
            "com.samsung.android.dqagent", "Device Quality Agent", TELEMETRY, CAUTION,
            "Диагностический агент Samsung, собирающий данные о качестве работы устройства. Основные функции не пострадают, но диагностика может стать недоступна."
        ),
        p(
            "com.huawei.bd", "HwUE (Huawei User Experience)", TELEMETRY, SAFE,
            "Сбор пользовательского опыта и телеметрии Huawei. Безопасно удалить."
        ),
        p(
            "com.huawei.hwdiagnosis", "HwDiagnosis", TELEMETRY, SAFE,
            "Диагностика устройства с отправкой данных на серверы Huawei. Безопасно удалить."
        ),
        p(
            "com.huawei.recsys", "HwIntelligentRecSystem", TELEMETRY, SAFE,
            "Система персональных рекомендаций Huawei. Безопасно удалить."
        ),
        p(
            "com.transsion.trancare", "TranCare", TELEMETRY, SAFE,
            "Телеметрия Transsion с отправкой данных на сторонние серверы. Безопасно удалить."
        ),
        p(
            "com.transsion.stasticalsales", "Transsion Statistical Sales", TELEMETRY, SAFE,
            "Сбор послепродажной телеметрии (номер телефона, IMSI). Безопасно удалить."
        ),
        p(
            "com.transsion.statisticalsales", "Transsion Sales Statistics", TELEMETRY, SAFE,
            "Статистика продаж и использования устройств Transsion. Безопасно удалить."
        ),
        p(
            "com.vivo.nps", "vivo NPS", TELEMETRY, SAFE,
            "Оценка пользовательского опыта vivo и сбор отзывов. Безопасно удалить."
        ),
        p(
            "com.qualcomm.qti.qms.service.telemetry", "Qualcomm Telemetry", TELEMETRY, SAFE,
            "Сервис телеметрии Qualcomm Mobile Security. Безопасно удалить для пользователя 0."
        ),
        p(
            "com.google.android.feedback", "Google Market Feedback Agent", TELEMETRY, SAFE,
            "Отправка отчётов о сбоях приложений в Google Play. Безопасно удалить."
        ),
        p(
            "com.google.android.gms.location.history", "Google Location History", TELEMETRY, SAFE,
            "Компонент истории геолокации Google. На работу GPS и карт не влияет, безопасно удалить."
        ),
        p(
            "com.google.android.gms.supervision", "Family Link Supervision", TELEMETRY, SAFE,
            "Компонент родительского контроля Google Family Link. Безопасно удалить, если не используете Family Link."
        ),
        p(
            "com.google.android.partnersetup", "Google Partner Setup", TELEMETRY, CAUTION,
            "Настройка партнёрских сервисов и приложений оператора. Обычно безопасно удалить, но на некоторых прошивках может влиять на первичную настройку."
        ),
        p(
            "com.google.android.onetimeinitializer", "Google One Time Initializer", TELEMETRY, SAFE,
            "Одноразовая инициализация Google-приложений при первой настройке. После завершения настройки безопасно удалить."
        ),
        p(
            "com.google.android.as", "Android System Intelligence", TELEMETRY, CAUTION,
            "Умные функции Android: живые субтитры, подсказки, распознавание музыки и другое. Удаление отключает эти функции, но базовая система работает."
        ),
        p(
            "com.google.android.as.oss", "Private Compute Services", TELEMETRY, CAUTION,
            "Изолированные вычисления для умных функций Android. Удаление может отключить живые субтитры и другие функции Android System Intelligence."
        ),

        // ───────────────────────────── Фоновые демоны ─────────────────────────────

        p(
            "com.miui.daemon", "MIUI Daemon", DAEMONS, SAFE,
            "Фоновый демон MIUI, собирающий диагностические данные и статистику. Безопасно удаляется для пользователя 0; на некоторых сборках могут отключиться второстепенные сервисные функции."
        ),
        p(
            "com.miui.wmsvc", "WMService (Xiaomi)", DAEMONS, SAFE,
            "Служба, запускаемая при загрузке, с доступом к интернету и GPS. Для работы системы не требуется, безопасно удалить."
        ),
        p(
            "com.nearme.deamon", "Nearme Daemon (OPPO/Realme)", DAEMONS, SAFE,
            "Фоновый демон, запускающий статистику Realme/OPPO при каждой загрузке. Безопасно удалить вместе с com.nearme.statistics.rom."
        ),
        p(
            "com.sec.android.daemonapp", "Unified Daemon (Samsung)", DAEMONS, SAFE,
            "Фоновый демон для виджетов погоды, новостей и финансов Samsung. Безопасно удалить, если не пользуетесь этими виджетами."
        ),
        p(
            "com.transsion.hamal", "Hamal (Transsion)", DAEMONS, SAFE,
            "Фоновая служба послепродажной аналитики Transsion. Безопасно удалить."
        ),
        p(
            "com.vivo.daemonService", "vivo Daemon Service", DAEMONS, CAUTION,
            "Служба безопасности/аккаунта vivo, работающая в фоне. На части прошивок может влиять на сервисы аккаунта vivo — удаляйте, только если ими не пользуетесь."
        ),

        // ───────────────────────────── Встроенные чистильщики ─────────────────────────────

        p(
            "com.miui.cleaner", "Mi Cleaner", CLEANERS, SAFE,
            "Встроенный «чистильщик» Xiaomi на базе Cheetah Mobile (реклама и сбор данных). Безопасно удалить — чистить можно этим приложением."
        ),
        p(
            "com.miui.cleanmaster", "Mi Cleaner (старый пакет)", CLEANERS, SAFE,
            "Устаревшее имя Mi Cleaner от Cheetah Mobile. Безопасно удалить, если пакет присутствует на устройстве."
        ),
        p(
            "com.miui.greenguard", "Security Guard Service (Xiaomi)", CLEANERS, SAFE,
            "Встроенный антивирус MIUI с движками Avast/AVL/Tencent и телеметрией. Безопасно удалить, если не пользуетесь проверкой MIUI."
        ),
        p(
            "com.coloros.phonemanager", "Phone Manager (ColorOS)", CLEANERS, SAFE,
            "Встроенный менеджер телефона Realme/OPPO: «оптимизация», очистка и проверка безопасности с телеметрией. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.oplus.phonemanager", "Phone Manager (Oplus)", CLEANERS, SAFE,
            "Менеджер устройства Oplus, работающий в фоне и проверяющий приложения. Безопасно удалить — стандартные настройки остаются доступны."
        ),
        p(
            "com.realme.securitycheck", "Realme Security Check", CLEANERS, SAFE,
            "Проверка безопасности Realme с рекламой и избыточными проверками. Безопасно удалить."
        ),
        p(
            "com.coloros.securityguard", "ColorOS Security Guard", CLEANERS, SAFE,
            "Модуль «Безопасность» в менеджере телефона (события безопасности, рекомендации). Безопасно удалить."
        ),
        p(
            "com.transsion.phonemaster", "Phone Master (Transsion)", CLEANERS, SAFE,
            "Встроенный клинер Tecno/Infinix/itel с рекламой и телеметрией. Безопасно удалить."
        ),
        p(
            "com.transsion.phonemanager", "PhoneMaster Services", CLEANERS, SAFE,
            "Служебная часть встроенного клинера Transsion. Безопасно удалить вместе с Phone Master."
        ),
        p(
            "com.vivo.widget.cleanspeed", "vivo Clean & Speed Widget", CLEANERS, SAFE,
            "Виджет очистки и ускорения vivo. Безопасно удалить."
        ),
        p(
            "com.vivo.safecenter", "vivo Security Center", CLEANERS, CAUTION,
            "Центр безопасности vivo (очистка, проверка, права). На части прошивок с ним связаны системные функции — удаляйте с осторожностью."
        ),
        p(
            "cn.nubia.garbagecleanwidget", "Nubia Clean Widget", CLEANERS, SAFE,
            "Виджет очистки Nubia. Безопасно удалить."
        ),
        p(
            "com.cleanmaster.sdk", "CleanMaster SDK", CLEANERS, SAFE,
            "Устаревший SDK CleanMaster, оставшийся от предустановленного клинера. Безопасно удалить."
        ),

        // ───────────────────────────── Софт оболочки: Xiaomi / HyperOS ─────────────────────────────

        p(
            "com.mi.global.bbs", "Mi Community", OEM, SAFE,
            "Форум и сообщество Xiaomi. Безопасно удалить."
        ),
        p(
            "com.mi.global.shop", "Mi Store", OEM, SAFE,
            "Фирменный магазин Xiaomi. Безопасно удалить."
        ),
        p(
            "com.xiaomi.mipicks", "GetApps (Mi Picks)", OEM, CAUTION,
            "Магазин приложений Xiaomi. На части прошивок через него обновляются системные приложения — удаляйте, только если есть Play Маркет или другой магазин."
        ),
        p(
            "com.xiaomi.gamecenter", "Xiaomi Games", OEM, SAFE,
            "Игровой центр с трекингом. На запуск игр не влияет, безопасно удалить."
        ),
        p(
            "com.xiaomi.gamecenter.sdk.service", "Xiaomi Game SDK Service", OEM, SAFE,
            "Служба игрового SDK Xiaomi. Для Game Turbo не требуется, безопасно удалить."
        ),
        p(
            "com.xiaomi.mirecycle", "Mi Recycle", OEM, SAFE,
            "Сервис оценки и сдачи устройств Xiaomi. Безопасно удалить."
        ),
        p(
            "com.xiaomi.scanner", "Mi Scanner", OEM, SAFE,
            "QR-сканер Xiaomi с широким набором разрешений. Безопасно удалить, если пользуетесь сканером в камере или Google."
        ),
        p(
            "com.xiaomi.midrop", "ShareMe (Mi Drop)", OEM, SAFE,
            "Файлообмен Xiaomi. Безопасно удалить, если не передаёте файлы между устройствами Xiaomi."
        ),
        p(
            "com.xiaomi.smarthome", "Mi Home", OEM, SAFE,
            "Управление умным домом Xiaomi. Удалите, если не используете устройства Mi Home."
        ),
        p(
            "com.xiaomi.account", "Аккаунт Xiaomi", OEM, CAUTION,
            "Аккаунт Xiaomi нужен для Xiaomi Cloud, Find Device, магазина и части системных сервисов. Не удаляйте, если пользуетесь экосистемой Xiaomi."
        ),
        p(
            "com.miui.cloudservice", "Xiaomi Cloud", OEM, CAUTION,
            "Синхронизация с Xiaomi Cloud (фото, контакты, заметки). Удаляйте, только если не пользуетесь облаком Xiaomi."
        ),
        p(
            "com.miui.cloudbackup", "Xiaomi Cloud Backup", OEM, CAUTION,
            "Резервное копирование в Xiaomi Cloud. Не удаляйте, если нужны облачные бэкапы."
        ),
        p(
            "com.miui.micloudsync", "Xiaomi Cloud Sync", OEM, CAUTION,
            "Синхронизация данных с Xiaomi Cloud. Удаляйте, только если не пользуетесь Xiaomi Cloud."
        ),
        p(
            "com.miui.cloudservice.sysbase", "Xiaomi Cloud SysBase", OEM, CAUTION,
            "Системная часть Xiaomi Cloud. Удаляется вместе с остальными облачными сервисами Xiaomi, если облако не нужно."
        ),
        p(
            "com.miui.notes", "Mi Notes", OEM, SAFE,
            "Заметки Xiaomi. Удалите, если пользуетесь другим приложением для заметок."
        ),
        p(
            "com.miui.calculator", "Mi Calculator", OEM, SAFE,
            "Калькулятор Xiaomi. Безопасно удалить при наличии замены."
        ),
        p(
            "com.miui.weather2", "Mi Weather", OEM, SAFE,
            "Погода Xiaomi с виджетом. Удалите, если пользуетесь другим погодным приложением."
        ),
        p(
            "com.miui.voiceassist", "Mi AI Voice Assistant", OEM, SAFE,
            "Голосовой ассистент Xiaomi (ориентирован в основном на Китай). Безопасно удалить."
        ),
        p(
            "com.mi.healthglobal", "Mi Fitness", OEM, SAFE,
            "Фитнес-приложение Xiaomi. Удалите, если не носите браслет или часы Xiaomi."
        ),
        p(
            "com.xiaomi.mi_connect_service", "Mi Connect Service", OEM, CAUTION,
            "Связка IoT-устройств Xiaomi и ПК. Удаляйте, если не используете экосистему Xiaomi; может перестать работать часть сценариев с планшетом/ПК."
        ),

        // ───────────────────────────── Софт оболочки: Realme / OPPO / OnePlus ─────────────────────────────

        p(
            "com.heytap.market", "HeyTap Market", OEM, SAFE,
            "Магазин приложений Realme/OPPO. Безопасно удалить при наличии Play Маркета; на некоторых прошивках он обновляет приложения Oplus."
        ),
        p(
            "com.heytap.themestore", "Theme Store", OEM, SAFE,
            "Магазин тем с большим числом разрешений и трекерами. Безопасно удалить."
        ),
        p(
            "com.heytap.music", "HeyTap Music", OEM, SAFE,
            "Музыкальный сервис Realme/OPPO. Безопасно удалить."
        ),
        p(
            "com.heytap.yoli", "HeyTap Video (Yoli)", OEM, SAFE,
            "Видеосервис Realme/OPPO с китайской аналитикой. Безопасно удалить."
        ),
        p(
            "com.heytap.cloud", "HeyTap Cloud", OEM, CAUTION,
            "Облако HeyTap. Не удаляйте, если пользуетесь резервными копиями и синхронизацией."
        ),
        p(
            "com.heytap.usercenter", "Аккаунт HeyTap", OEM, CAUTION,
            "Аккаунт HeyTap/Realme/OPPO, нужный для облака, магазина и части сервисов. Удаляйте, только если не используете аккаунт."
        ),
        p(
            "com.heytap.mcs", "HeyTap MCS (push)", OEM, CAUTION,
            "Служба push-уведомлений HeyTap с трекерами. Удаление может сломать уведомления приложений, завязанных на HeyTap Push."
        ),
        p(
            "com.heytap.openid", "HeyTap OpenID", OEM, CAUTION,
            "Идентификация устройства для сервисов HeyTap. Удаление может нарушить работу облачного диска и части сервисов Realme/OPPO."
        ),
        p(
            "com.oplus.vip", "My OPPO / My Realme", OEM, SAFE,
            "Клубный сервис и аккаунт-маркетинг OPPO/Realme. Безопасно удалить."
        ),
        p(
            "com.oplus.games", "Oplus Games", OEM, SAFE,
            "Игровой центр Oplus. На запуск игр не влияет, безопасно удалить."
        ),
        p(
            "com.oplus.tips", "Oplus Tips", OEM, SAFE,
            "Приложение с подсказками по устройству. Безопасно удалить."
        ),
        p(
            "com.oplus.studycenter", "Oplus Study Center", OEM, SAFE,
            "Образовательное приложение OPPO для детей (в основном для Китая). Безопасно удалить."
        ),
        p(
            "com.realme.link", "realme Link", OEM, SAFE,
            "Приложение для IoT-устройств realme. Удалите, если не используете наушники, часы или другие устройства realme."
        ),
        p(
            "com.realme.wellbeing", "realme Wellbeing", OEM, SAFE,
            "Режим сна и ограничения приложений realme. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.realme.as.music", "realme Music", OEM, SAFE,
            "Музыкальное приложение realme. Безопасно удалить."
        ),
        p(
            "com.coloros.gamespace", "Game Space", OEM, SAFE,
            "Игровой режим и оптимизация Realme/OPPO. Удалите, если не пользуетесь игровыми функциями."
        ),
        p(
            "com.coloros.gamespaceui", "Game Space UI", OEM, SAFE,
            "Интерфейс Game Space. Удаляется вместе с com.coloros.gamespace."
        ),
        p(
            "com.coloros.assistantscreen", "Shelf (At a Glance)", OEM, SAFE,
            "Виджет-панель Shelf на рабочем столе ColorOS. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.oplus.leftscreen", "Leftmost Screen (HiAssistant)", OEM, SAFE,
            "Лента новостей и виджетов слева от рабочего стола. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.oneplus.store", "OnePlus Store", OEM, SAFE,
            "Фирменный магазин OnePlus. Безопасно удалить."
        ),
        p(
            "com.oneplus.membership", "Red Cable Club", OEM, SAFE,
            "Клуб участников OnePlus с бонусами и уведомлениями. Безопасно удалить."
        ),
        p(
            "com.oneplus.brickmode", "Zen Mode", OEM, SAFE,
            "Режим Zen для цифровой детоксикации. Безопасно удалить."
        ),

        // ───────────────────────────── Софт оболочки: Samsung ─────────────────────────────

        p(
            "com.samsung.android.app.tips", "Samsung Tips", OEM, SAFE,
            "Приложение с подсказками по One UI. Безопасно удалить."
        ),
        p(
            "com.samsung.android.bixby.agent", "Bixby Voice", OEM, SAFE,
            "Голосовой ассистент Bixby. Безопасно удалить, если не пользуетесь Bixby."
        ),
        p(
            "com.samsung.android.bixby.wakeup", "Bixby Wakeup", OEM, SAFE,
            "Фоновая активация Bixby по голосу. Безопасно удалить вместе с Bixby Voice."
        ),
        p(
            "com.samsung.android.bixby.voiceinput", "Bixby Voice Input", OEM, SAFE,
            "Голосовой ввод Bixby. Безопасно удалить вместе с Bixby Voice."
        ),
        p(
            "com.samsung.android.bixbyvision.framework", "Bixby Vision Framework", OEM, SAFE,
            "Фреймворк распознавания изображений Bixby Vision. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.samsung.android.app.reminder", "Samsung Reminder", OEM, SAFE,
            "Напоминания Samsung. Удалите, если пользуетесь другим планировщиком."
        ),
        p(
            "com.samsung.android.game.gamehome", "Game Launcher", OEM, SAFE,
            "Игровой лаунчер Samsung. Безопасно удалить, если не пользуетесь игровыми инструментами."
        ),
        p(
            "com.samsung.android.game.gametools", "Game Booster", OEM, SAFE,
            "Игровые инструменты Samsung (запись, блокировка уведомлений). Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.samsung.android.game.gos", "Game Optimizing Service", OEM, CAUTION,
            "Служба оптимизации игр Samsung. Удаление может изменить тепловые профили и поведение игр; удаляйте, только если понимаете последствия."
        ),
        p(
            "com.sec.android.app.sbrowser", "Samsung Internet", OEM, SAFE,
            "Браузер Samsung. Безопасно удалить, если установлен другой браузер."
        ),
        p(
            "com.samsung.android.mdx", "Link to Windows", OEM, SAFE,
            "Связка Samsung с Windows (Your Phone). Безопасно удалить, если не используете подключение к ПК."
        ),

        // ───────────────────────────── Софт оболочки: Huawei / Honor ─────────────────────────────

        p(
            "com.huawei.browser", "Huawei Browser", OEM, SAFE,
            "Браузер Huawei. Безопасно удалить, если есть другой браузер."
        ),
        p(
            "com.huawei.himovie.overseas", "Huawei Video", OEM, SAFE,
            "Видеосервис Huawei с трекерами. Безопасно удалить."
        ),
        p(
            "com.huawei.music", "Huawei Music", OEM, SAFE,
            "Музыкальное приложение Huawei. Безопасно удалить."
        ),
        p(
            "com.huawei.health", "Huawei Health", OEM, CAUTION,
            "Здоровье и связка с носимыми устройствами Huawei. Не удаляйте, если пользуетесь часами или браслетом Huawei."
        ),
        p(
            "com.huawei.vassistant", "HiVoice", OEM, SAFE,
            "Голосовой ассистент Huawei. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.huawei.phoneservice", "HiCare", OEM, SAFE,
            "Сервис поддержки Huawei. Безопасно удалить, если не обращаетесь в поддержку."
        ),
        p(
            "com.huawei.fans", "Huawei Fans", OEM, SAFE,
            "Форум и сообщество Huawei. Безопасно удалить."
        ),
        p(
            "com.huawei.appmarket", "AppGallery", OEM, CAUTION,
            "Магазин приложений Huawei. Через него обновляются HMS-приложения; не удаляйте, если нет Play Маркета или другого магазина."
        ),

        // ───────────────────────────── Софт оболочки: vivo / Transsion ─────────────────────────────

        p(
            "com.vivo.appstore", "V-Appstore", OEM, SAFE,
            "Магазин приложений vivo. Безопасно удалить при наличии Play Маркета."
        ),
        p(
            "com.vivo.browser", "vivo Browser", OEM, SAFE,
            "Браузер vivo с трекерами. Безопасно удалить, если есть другой браузер."
        ),
        p(
            "com.vivo.assistant", "Jovi Assistant", OEM, SAFE,
            "Голосовой ассистент vivo. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.vivo.feedback", "vivo Feedback", OEM, SAFE,
            "Отправка отзывов и оценок устройства. Безопасно удалить."
        ),
        p(
            "com.transsion.phoenix", "Phoenix Browser", OEM, SAFE,
            "Браузер Transsion. Безопасно удалить, если есть другой браузер."
        ),
        p(
            "com.transsion.carlcare", "Carlcare", OEM, SAFE,
            "Сервис послепродажного обслуживания Transsion. Безопасно удалить."
        ),
        p(
            "com.transsion.tecnospot", "TECNO SPOT", OEM, SAFE,
            "Фирменное сообщество и сервис TECNO. Безопасно удалить."
        ),

        // ───────────────────────────── Google-приложения ─────────────────────────────

        p(
            "com.google.android.youtube", "YouTube", GOOGLE, SAFE,
            "Клиент YouTube. Не входит в Play Services, безопасно удалить и при необходимости установить заново из Play Маркета."
        ),
        p(
            "com.google.android.apps.youtube.music", "YouTube Music", GOOGLE, SAFE,
            "Музыкальный клиент YouTube. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.google.android.apps.maps", "Google Карты", GOOGLE, SAFE,
            "Карты Google. Безопасно удалить, если пользуетесь другим навигатором."
        ),
        p(
            "com.google.android.apps.photos", "Google Фото", GOOGLE, SAFE,
            "Галерея и облачная синхронизация Google. Удаляйте, только если не храните фото в Google Фото."
        ),
        p(
            "com.google.android.gm", "Gmail", GOOGLE, SAFE,
            "Почтовый клиент Gmail. Безопасно удалить, если пользуетесь другим почтовиком."
        ),
        p(
            "com.google.android.calendar", "Google Календарь", GOOGLE, SAFE,
            "Календарь Google. Безопасно удалить при наличии замены."
        ),
        p(
            "com.google.android.apps.docs", "Google Диск", GOOGLE, SAFE,
            "Облачный диск Google. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.google.android.apps.magazines", "Google Новости", GOOGLE, SAFE,
            "Новостная лента Google. Безопасно удалить."
        ),
        p(
            "com.google.android.videos", "Google TV", GOOGLE, SAFE,
            "Магазин фильмов и сериалов Google TV. Безопасно удалить."
        ),
        p(
            "com.google.android.apps.podcasts", "Google Подкасты", GOOGLE, SAFE,
            "Клиент подкастов Google. Безопасно удалить."
        ),
        p(
            "com.google.android.play.games", "Google Play Игры", GOOGLE, SAFE,
            "Игровой сервис Google Play. На запуск игр не влияет, безопасно удалить."
        ),
        p(
            "com.google.android.apps.subscriptions.red", "Google One", GOOGLE, SAFE,
            "Управление подпиской Google One и хранилищем. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.google.android.apps.books", "Google Книги", GOOGLE, SAFE,
            "Магазин и читалка Google Книг. Безопасно удалить."
        ),
        p(
            "com.google.android.apps.tachyon", "Google Meet", GOOGLE, SAFE,
            "Видеозвонки Google Meet. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.google.android.apps.googleassistant", "Google Ассистент", GOOGLE, SAFE,
            "Голосовой ассистент Google. Безопасно удалить, если не пользуетесь голосовым управлением."
        ),
        p(
            "com.google.android.apps.bard", "Google Gemini", GOOGLE, SAFE,
            "AI-ассистент Gemini. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.google.android.apps.chromecast.app", "Google Home", GOOGLE, SAFE,
            "Управление Chromecast и умным домом Google. Удалите, если не используете."
        ),
        p(
            "com.google.android.projection.gearhead", "Android Auto", GOOGLE, SAFE,
            "Проекция смартфона на автомобильный экран. Безопасно удалить, если не подключаете телефон к машине."
        ),
        p(
            "com.google.android.apps.wellbeing", "Digital Wellbeing", GOOGLE, SAFE,
            "Цифровое благополучие: экранное время, режимы фокусировки и родительский контроль. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.google.android.calculator", "Калькулятор Google", GOOGLE, SAFE,
            "Калькулятор Google. Безопасно удалить при наличии замены."
        ),
        p(
            "com.google.android.keep", "Google Keep", GOOGLE, SAFE,
            "Заметки Google. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.google.android.googlequicksearchbox", "Приложение Google", GOOGLE, CAUTION,
            "Поиск Google, лента Discover и «Ок, Google». Удаление ломает голосовой поиск и часть виджетов, но не Play Services."
        ),
        p(
            "com.google.android.tts", "Синтез речи Google", GOOGLE, CAUTION,
            "Озвучка текста (TTS). Удаление отключит голосовые подсказки в навигаторах и специальных возможностях."
        ),
        p(
            "com.google.android.inputmethod.latin", "Gboard", GOOGLE, CAUTION,
            "Клавиатура Gboard. Не удаляйте, если на устройстве не установлена другая клавиатура."
        ),
        p(
            "com.google.android.apps.messaging", "Google Сообщения", GOOGLE, CAUTION,
            "SMS/RCS-приложение Google. Не удаляйте, если оно используется как приложение для SMS по умолчанию."
        ),
        p(
            "com.google.android.dialer", "Телефон Google", GOOGLE, CAUTION,
            "Звонилка Google. На некоторых прошивках является приложением по умолчанию — сначала установите замену."
        ),
        p(
            "com.google.android.deskclock", "Часы Google", GOOGLE, CAUTION,
            "Будильник, таймер и секундомер Google. Удаляйте, только если есть замена."
        ),

        // ───────────────────────────── Предустановленный сторонний софт ─────────────────────────────

        p(
            "com.amazon.appmanager", "Amazon App Manager", PREINSTALLED, SAFE,
            "Служба предустановленных приложений Amazon (сбор данных об устройстве). Безопасно удалить."
        ),
        p(
            "com.amazon.mShop.android.shopping", "Amazon Shopping", PREINSTALLED, SAFE,
            "Магазин Amazon. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.amazon.venezia", "Amazon Appstore", PREINSTALLED, SAFE,
            "Магазин приложений Amazon. Безопасно удалить на смартфоне (на Fire-планшетах не удаляйте)."
        ),
        p(
            "com.amazon.mp3", "Amazon Music", PREINSTALLED, SAFE,
            "Музыкальный сервис Amazon. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.amazon.kindle", "Kindle", PREINSTALLED, SAFE,
            "Читалка Amazon Kindle. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.facebook.appmanager", "Facebook App Manager", PREINSTALLED, SAFE,
            "Служба управления и обновления приложений Facebook. Безопасно удалить."
        ),
        p(
            "com.facebook.services", "Facebook Services", PREINSTALLED, SAFE,
            "Фоновая служба Facebook. Безопасно удалить, если не пользуетесь приложениями Meta."
        ),
        p(
            "com.facebook.system", "Facebook App Installer", PREINSTALLED, SAFE,
            "Установщик приложений Facebook, подталкивающий к установке клиента. Безопасно удалить."
        ),
        p(
            "com.facebook.katana", "Facebook", PREINSTALLED, SAFE,
            "Клиент Facebook. Безопасно удалить и при необходимости установить из Play Маркета."
        ),
        p(
            "com.facebook.orca", "Facebook Messenger", PREINSTALLED, SAFE,
            "Мессенджер Facebook. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.instagram.android", "Instagram", PREINSTALLED, SAFE,
            "Клиент Instagram. Безопасно удалить и при необходимости установить заново."
        ),
        p(
            "com.microsoft.skydrive", "Microsoft OneDrive", PREINSTALLED, SAFE,
            "Облачное хранилище OneDrive. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.microsoft.office.outlook", "Microsoft Outlook", PREINSTALLED, SAFE,
            "Почтовый клиент Outlook. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.microsoft.office.word", "Microsoft Word", PREINSTALLED, SAFE,
            "Мобильный Word. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.microsoft.office.excel", "Microsoft Excel", PREINSTALLED, SAFE,
            "Мобильный Excel. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.microsoft.office.powerpoint", "Microsoft PowerPoint", PREINSTALLED, SAFE,
            "Мобильный PowerPoint. Безопасно удалить, если не пользуетесь."
        ),
        p(
            "com.linkedin.android", "LinkedIn", PREINSTALLED, SAFE,
            "Социальная сеть LinkedIn. Безопасно удалить."
        ),
        p(
            "com.netflix.mediaclient", "Netflix", PREINSTALLED, SAFE,
            "Клиент Netflix. Безопасно удалить и установить заново при необходимости."
        ),
        p(
            "com.netflix.partner.activation", "Netflix Activation", PREINSTALLED, SAFE,
            "Партнёрский модуль активации подписки Netflix. Безопасно удалить, если не пользуетесь Netflix."
        ),
        p(
            "com.spotify.music", "Spotify", PREINSTALLED, SAFE,
            "Музыкальный стриминг Spotify. Безопасно удалить."
        ),
        p(
            "com.booking", "Booking.com", PREINSTALLED, SAFE,
            "Сервис бронирования Booking.com. Безопасно удалить."
        ),
        p(
            "com.opera.preinstall", "Opera Preinstall", PREINSTALLED, SAFE,
            "Предустановочные данные браузера Opera с трекинговыми метками. Безопасно удалить."
        ),
        p(
            "com.ebay.mobile", "eBay", PREINSTALLED, SAFE,
            "Клиент eBay. Безопасно удалить."
        ),
        p(
            "com.dropbox.android", "Dropbox", PREINSTALLED, SAFE,
            "Облачное хранилище Dropbox. Безопасно удалить."
        ),
        p(
            "com.evernote", "Evernote", PREINSTALLED, SAFE,
            "Заметки Evernote. Безопасно удалить."
        ),
        p(
            "com.tripadvisor.tripadvisor", "Tripadvisor", PREINSTALLED, SAFE,
            "Сервис путешествий Tripadvisor. Безопасно удалить."
        ),
        p(
            "com.alibaba.aliexpresshd", "AliExpress", PREINSTALLED, SAFE,
            "Магазин AliExpress. Безопасно удалить."
        ),
        p(
            "com.zhiliaoapp.musically", "TikTok", PREINSTALLED, SAFE,
            "Клиент TikTok. Безопасно удалить и при необходимости установить заново."
        ),
        p(
            "com.baidu.searchbox", "Baidu", PREINSTALLED, SAFE,
            "Поисковик Baidu (предустанавливается в некоторых регионах). Безопасно удалить."
        ),

        // ───────────────────────────── Системные компоненты (защищены от удаления) ─────────────────────────────

        p(
            "com.android.systemui", "System UI", CORE, UNSAFE,
            "Интерфейс Android: статус-бар, шторка уведомлений, навигация. Удаление делает систему неработоспособной."
        ),
        p(
            "com.android.settings", "Настройки Android", CORE, UNSAFE,
            "Системные настройки. Удаление лишит возможности настраивать устройство и может нарушить загрузку."
        ),
        p(
            "com.android.packageinstaller", "Установщик пакетов", CORE, UNSAFE,
            "Установка и удаление приложений. Удаление ломает установку APK."
        ),
        p(
            "com.android.providers.settings", "Провайдер настроек", CORE, UNSAFE,
            "Хранит системные настройки. Удаление приведёт к сбросу параметров и нестабильности системы."
        ),
        p(
            "com.android.launcher3", "Лаунчер Android", CORE, UNSAFE,
            "Стандартный рабочий стол AOSP; на части прошивок является основным лаунчером. Не удаляйте без замены."
        ),
        p(
            "com.android.phone", "Телефония Android", CORE, UNSAFE,
            "Телефонная связь и SMS. Удаление лишит устройство связи."
        ),
        p(
            "com.android.updater", "Mi Updater", CORE, UNSAFE,
            "Системный updater Xiaomi. По данным сообщества, удаление может привести к bootloop."
        ),
        p(
            "com.miui.core", "MIUI Core", CORE, UNSAFE,
            "Базовый системный компонент MIUI/HyperOS. Удаление нарушит работу системы."
        ),
        p(
            "com.miui.home", "Системный лаунчер MIUI", CORE, UNSAFE,
            "Рабочий стол MIUI/HyperOS. Удаление без замены оставит устройство без лаунчера."
        ),
        p(
            "com.miui.securitycenter", "Безопасность MIUI", CORE, UNSAFE,
            "Центр безопасности и разрешений MIUI/HyperOS; на него завязаны многие системные функции."
        ),
        p(
            "com.miui.securitycore", "Security Core (MIUI)", CORE, UNSAFE,
            "Ядро приложения «Безопасность». Удаление нарушает работу Security Center и может привести к проблемам с загрузкой."
        ),
        p(
            "com.miui.packageinstaller", "Установщик пакетов MIUI", CORE, UNSAFE,
            "Системный установщик MIUI. На китайских прошивках удаление вызывает bootloop."
        ),
        p(
            "com.xiaomi.misettings", "Настройки Xiaomi", CORE, UNSAFE,
            "Системное приложение настроек Xiaomi. Удалять нельзя."
        ),
        p(
            "com.oplus.ota", "Обновление системы Oplus", CORE, UNSAFE,
            "Системные обновления Realme/OPPO/OnePlus. Удаление нарушает обновление и восстановление прошивки."
        ),
        p(
            "com.oplus.romupdate", "ROM Update Service", CORE, UNSAFE,
            "Служба обновления прошивки Oplus. Не удаляйте."
        ),
        p(
            "com.coloros.safecenter", "Центр безопасности ColorOS", CORE, UNSAFE,
            "Системный центр безопасности и разрешений ColorOS. Удаление может нарушить работу системы."
        ),
        p(
            "com.sec.android.app.launcher", "One UI Home", CORE, UNSAFE,
            "Системный лаунчер Samsung. Удаление без замены оставит устройство без рабочего стола."
        ),
        p(
            "com.wssyncmldm", "Samsung Software Update", CORE, UNSAFE,
            "Системное обновление Samsung. Удаление нарушает получение обновлений и может дестабилизировать систему."
        ),
        p(
            "com.huawei.systemmanager", "Диспетчер телефона Huawei", CORE, UNSAFE,
            "Системный менеджер EMUI: разрешения, батарея, безопасность. Удаление нарушит работу системы."
        ),
        p(
            "com.huawei.hwid", "HMS Core", CORE, UNSAFE,
            "Службы Huawei Mobile Services: Huawei ID, AppGallery, push и часть системных функций."
        ),
        p(
            "com.huawei.android.launcher", "Лаунчер Huawei", CORE, UNSAFE,
            "Рабочий стол EMUI. Не удаляйте без установленной замены."
        ),
        p(
            "com.google.android.gms", "Google Play Services", CORE, UNSAFE,
            "Ядро сервисов Google: аккаунты, push, геолокация, Play Маркет. Удаление ломает большинство приложений и может нарушить загрузку."
        ),
        p(
            "com.google.android.gsf", "Google Services Framework", CORE, UNSAFE,
            "Системный фреймворк сервисов Google. Удаление нарушает авторизацию и синхронизацию."
        ),
        p(
            "com.android.vending", "Google Play Маркет", CORE, UNSAFE,
            "Магазин приложений Google. Удаление лишает обновлений приложений и Play Services."
        ),
        p(
            "com.google.android.webview", "Android System WebView", CORE, UNSAFE,
            "Системный WebView, используемый приложениями для показа веб-контента. Удаление ломает множество приложений."
        ),
        p(
            "com.android.webview", "System WebView (AOSP)", CORE, UNSAFE,
            "AOSP-вариант системного WebView. Удаление ломает приложения с встроенным браузером."
        ),
        p(
            "com.google.android.setupwizard", "Google Setup Wizard", CORE, UNSAFE,
            "Мастер первичной настройки Google. Удаление может сделать невозможной настройку после сброса."
        ),
        p(
            "com.google.android.packageinstaller", "Google Package Installer", CORE, UNSAFE,
            "Системный установщик приложений Google. Удаление ломает установку и обновление APK."
        )
    )

    val byPackage: Map<String, DebloatPackage> = packages.associateBy { it.packageName }

    /** Пакеты, которые Quick Optimize принудительно останавливает (реклама/телеметрия/клинеры). */
    val forceStopCandidates: List<String> = packages
        .filter {
            it.risk == RiskLevel.SAFE &&
                it.category in setOf(
                    DebloatCategory.ADS,
                    DebloatCategory.TELEMETRY,
                    DebloatCategory.CLEANERS,
                    DebloatCategory.DAEMONS
                )
        }
        .map { it.packageName }
}
