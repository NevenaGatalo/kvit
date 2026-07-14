package com.owlcoder.kvit.feature.onboarding

import com.owlcoder.kvit.util.AppLocale

/**
 * Structured Terms & Privacy document for Kvit. Kvit is a fully offline,
 * account-free subscription tracker whose only network use is fetching daily
 * FX rates — the copy reflects exactly that, so it stays honest and short of
 * enterprise clauses that don't apply.
 */
data class TermsSection(val title: String, val text: String)

data class TermsDocument(
    val title: String,
    val intro: String,
    val lastUpdated: String,
    val sections: List<TermsSection>,
)

/** Pick the document for the active app language tag. */
fun termsFor(languageTag: String): TermsDocument = when {
    languageTag.startsWith(AppLocale.FRENCH) -> FrTerms
    languageTag.startsWith("en") -> EnTerms
    else -> SrTerms
}

internal val EnTerms = TermsDocument(
    title = "Terms & Privacy",
    intro = "Please read these terms before using Kvit. By tapping “I agree & continue” you accept them. Kvit is a personal, offline subscription tracker — there is no account and no cloud.",
    lastUpdated = "Last updated: July 11, 2026.",
    sections = listOf(
        TermsSection(
            "1. Acceptance",
            "By installing and using Kvit you accept these Terms & Privacy. If you do not accept them, please do not use the app. These terms apply to the whole application on this device.",
        ),
        TermsSection(
            "2. Your data stays on your device",
            "Kvit stores everything you enter — subscription names, amounts, dates, categories, notes and settings — locally on this device only. There is no account, no sign-in and no server that holds a copy of your data. Uninstalling the app or using “Delete all data” permanently removes it.",
        ),
        TermsSection(
            "3. Exchange rates (the only network use)",
            "If you turn on currency conversion, Kvit fetches daily exchange rates from frankfurter.dev, which serves reference rates published by the European Central Bank. Only the currency codes you use are requested. No personal or financial data — no subscription names, amounts or identifiers — is ever sent. The feature is optional; with it off, Kvit makes no network requests, and you can always enter rates manually.",
        ),
        TermsSection(
            "4. Notifications",
            "If you enable reminders, Kvit schedules local notifications on this device to alert you before a subscription renews. These are generated on-device and are not sent through any external service. You can turn them off at any time in Settings.",
        ),
        TermsSection(
            "5. Permitted use",
            "Kvit is provided for your personal use in tracking your own subscriptions. You agree not to misuse the app, attempt to tamper with it, or use it in a way that breaks applicable law.",
        ),
        TermsSection(
            "6. Accuracy & your responsibility",
            "Kvit helps you organize and estimate your subscription spending, including totals and converted amounts. These figures are estimates based on the data you enter and the exchange rates available; they may differ from what your bank or provider actually charges. You are responsible for the accuracy of what you enter and for your own financial decisions. Always verify important dates and amounts with the provider.",
        ),
        TermsSection(
            "7. No warranty & limitation of liability",
            "Kvit is provided “as is”, without warranty of any kind. To the extent permitted by law, the developer is not liable for any loss — including missed cancellations, unexpected charges, incorrect totals or data loss — arising from use of the app. You use it at your own discretion and risk.",
        ),
        TermsSection(
            "8. Third-party service",
            "The exchange-rate feature depends on frankfurter.dev, a service the developer does not control. Its availability, accuracy and terms are its own. Kvit is not responsible for changes to, or downtime of, that service; when it is unavailable, your manual rates continue to work.",
        ),
        TermsSection(
            "9. Changes to these terms",
            "These terms may be updated as Kvit changes — for example when a new feature is added. Material changes will be reflected in the app. Continuing to use Kvit after an update means you accept the revised terms.",
        ),
        TermsSection(
            "10. Contact",
            "For questions about these terms or your privacy, contact the developer through the app’s store listing support channel.",
        ),
    ),
)

internal val SrTerms = TermsDocument(
    title = "Uslovi i privatnost",
    intro = "Pročitaj ove uslove pre korišćenja Kvita. Dodirom na „Prihvatam i nastavljam“ prihvataš ih. Kvit je lični, offline pratilac pretplata — nema naloga ni cloud-a.",
    lastUpdated = "Poslednja izmena: 11. jul 2026.",
    sections = listOf(
        TermsSection(
            "1. Prihvatanje",
            "Instalacijom i korišćenjem Kvita prihvataš ove Uslove i privatnost. Ako ih ne prihvataš, nemoj koristiti aplikaciju. Ovi uslovi važe za celu aplikaciju na ovom uređaju.",
        ),
        TermsSection(
            "2. Tvoji podaci ostaju na uređaju",
            "Kvit čuva sve što uneseš — nazive pretplata, iznose, datume, kategorije, beleške i podešavanja — isključivo lokalno na ovom uređaju. Nema naloga, nema prijave i nema servera koji drži kopiju tvojih podataka. Deinstalacija aplikacije ili opcija „Obriši sve podatke“ ih trajno uklanja.",
        ),
        TermsSection(
            "3. Kursevi valuta (jedina upotreba mreže)",
            "Ako uključiš konverziju valuta, Kvit preuzima dnevne kurseve sa frankfurter.dev, koji servira referentne kurseve Evropske centralne banke. Traže se samo oznake valuta koje koristiš. Nijedan lični ni finansijski podatak — nazivi pretplata, iznosi ili identifikatori — nikada se ne šalje. Funkcija je opciona; dok je isključena, Kvit ne pravi mrežne zahteve, a kurseve uvek možeš uneti ručno.",
        ),
        TermsSection(
            "4. Obaveštenja",
            "Ako uključiš podsetnike, Kvit zakazuje lokalna obaveštenja na ovom uređaju da te upozori pre obnove pretplate. Ona se generišu na uređaju i ne šalju se kroz nijedan eksterni servis. Možeš ih isključiti u svakom trenutku u Podešavanjima.",
        ),
        TermsSection(
            "5. Dozvoljena upotreba",
            "Kvit je namenjen tvojoj ličnoj upotrebi za praćenje sopstvenih pretplata. Saglasan/na si da nećeš zloupotrebljavati aplikaciju, pokušavati da je izmeniš niti je koristiti na način koji krši važeće propise.",
        ),
        TermsSection(
            "6. Tačnost i tvoja odgovornost",
            "Kvit ti pomaže da organizuješ i proceniš troškove pretplata, uključujući zbirove i konvertovane iznose. Ti brojevi su procene zasnovane na podacima koje uneseš i dostupnim kursevima; mogu se razlikovati od onoga što ti banka ili provajder stvarno naplati. Ti si odgovoran/na za tačnost unosa i za sopstvene finansijske odluke. Važne datume i iznose uvek proveri kod provajdera.",
        ),
        TermsSection(
            "7. Bez garancija i ograničenje odgovornosti",
            "Kvit se pruža „takav kakav jeste“, bez ikakvih garancija. U meri dozvoljenoj zakonom, autor ne odgovara za bilo kakav gubitak — uključujući propuštena otkazivanja, neočekivane naplate, netačne zbirove ili gubitak podataka — nastao usled korišćenja aplikacije. Koristiš je na sopstvenu odgovornost i rizik.",
        ),
        TermsSection(
            "8. Servis treće strane",
            "Funkcija kurseva zavisi od frankfurter.dev, servisa koji autor ne kontroliše. Njegova dostupnost, tačnost i uslovi su njegovi sopstveni. Kvit ne odgovara za izmene ili nedostupnost tog servisa; kada nije dostupan, tvoji ručno uneti kursevi i dalje rade.",
        ),
        TermsSection(
            "9. Izmene uslova",
            "Ovi uslovi mogu biti ažurirani kako se Kvit menja — na primer kada se doda nova funkcija. Značajne izmene biće prikazane u aplikaciji. Nastavak korišćenja Kvita nakon izmene znači da prihvataš izmenjene uslove.",
        ),
        TermsSection(
            "10. Kontakt",
            "Za pitanja o ovim uslovima ili tvojoj privatnosti, obrati se autoru preko kanala podrške na listingu prodavnice aplikacija.",
        ),
    ),
)

internal val FrTerms = TermsDocument(
    title = "Conditions & confidentialité",
    intro = "Veuillez lire ces conditions avant d’utiliser Kvit. En appuyant sur « J’accepte et continue », vous les acceptez. Kvit est un suivi d’abonnements personnel et hors ligne — sans compte ni cloud.",
    lastUpdated = "Dernière mise à jour : 11 juillet 2026.",
    sections = listOf(
        TermsSection(
            "1. Acceptation",
            "En installant et en utilisant Kvit, vous acceptez ces Conditions & confidentialité. Si vous ne les acceptez pas, n’utilisez pas l’application. Ces conditions s’appliquent à toute l’application sur cet appareil.",
        ),
        TermsSection(
            "2. Vos données restent sur l’appareil",
            "Kvit enregistre tout ce que vous saisissez — noms d’abonnements, montants, dates, catégories, notes et réglages — uniquement en local sur cet appareil. Aucun compte, aucune connexion, aucun serveur ne conserve une copie de vos données. Désinstaller l’application ou utiliser « Supprimer toutes les données » les efface définitivement.",
        ),
        TermsSection(
            "3. Taux de change (seule utilisation réseau)",
            "Si vous activez la conversion de devises, Kvit récupère les taux quotidiens depuis frankfurter.dev, qui diffuse les taux de référence de la Banque centrale européenne. Seuls les codes des devises que vous utilisez sont demandés. Aucune donnée personnelle ou financière — noms d’abonnements, montants ou identifiants — n’est jamais envoyée. La fonction est facultative ; désactivée, Kvit ne fait aucune requête réseau, et vous pouvez toujours saisir les taux manuellement.",
        ),
        TermsSection(
            "4. Notifications",
            "Si vous activez les rappels, Kvit programme des notifications locales sur cet appareil pour vous alerter avant un renouvellement. Elles sont générées sur l’appareil et ne transitent par aucun service externe. Vous pouvez les désactiver à tout moment dans les Réglages.",
        ),
        TermsSection(
            "5. Utilisation autorisée",
            "Kvit est destiné à votre usage personnel pour suivre vos propres abonnements. Vous acceptez de ne pas détourner l’application, de ne pas tenter de la modifier ni de l’utiliser d’une manière contraire à la loi applicable.",
        ),
        TermsSection(
            "6. Exactitude et votre responsabilité",
            "Kvit vous aide à organiser et estimer vos dépenses d’abonnement, y compris les totaux et les montants convertis. Ces chiffres sont des estimations basées sur vos saisies et les taux disponibles ; ils peuvent différer de ce que votre banque ou fournisseur facture réellement. Vous êtes responsable de l’exactitude de vos saisies et de vos décisions financières. Vérifiez toujours les dates et montants importants auprès du fournisseur.",
        ),
        TermsSection(
            "7. Absence de garantie et limitation de responsabilité",
            "Kvit est fourni « en l’état », sans garantie d’aucune sorte. Dans la mesure permise par la loi, le développeur n’est pas responsable des pertes — y compris annulations manquées, prélèvements inattendus, totaux erronés ou perte de données — résultant de l’utilisation de l’application. Vous l’utilisez à votre seule discrétion et à vos risques.",
        ),
        TermsSection(
            "8. Service tiers",
            "La fonction de taux dépend de frankfurter.dev, un service que le développeur ne contrôle pas. Sa disponibilité, son exactitude et ses conditions lui sont propres. Kvit n’est pas responsable de ses changements ou de son indisponibilité ; lorsqu’il est indisponible, vos taux manuels continuent de fonctionner.",
        ),
        TermsSection(
            "9. Modifications des conditions",
            "Ces conditions peuvent être mises à jour à mesure que Kvit évolue — par exemple lors de l’ajout d’une fonction. Les changements importants seront reflétés dans l’application. Continuer à utiliser Kvit après une mise à jour vaut acceptation des conditions révisées.",
        ),
        TermsSection(
            "10. Contact",
            "Pour toute question sur ces conditions ou votre confidentialité, contactez le développeur via le canal d’assistance de la fiche de l’application.",
        ),
    ),
)
