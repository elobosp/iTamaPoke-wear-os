// The tutorial's words. The core has none for the watch's own gestures.
package com.itamapoke.wear.tutorial

/** One page: a short title and what to read under the drawing. */
class Tip(val title: String, val lines: List<String>)

/** Title first, then up to four lines; in the order the pages are shown. */
private fun page(title: String, vararg lines: String) = Tip(title, lines.toList())

private val ES = listOf(
    page("EL BISEL", "Gíralo: mueve", "la selección.", "El botón", "confirma."),
    page("VOLVER", "Pulsa el botón", "dos veces", "seguidas para", "volver atrás."),
    page("DESLIZA", "Arriba: ficha", "Abajo: ajustes", "A un lado:", "Pokédex"),
    page("TOCA", "Nombre: menú", "Mascota: caricia", "3 s en ella:", "liberarla"),
    page("BOTONES", "Comer · Jugar", "Luz · Limpiar", "Elige y pulsa", "el botón."),
    page("LA FICHA", "Combate y", "entrenamiento,", "expedición", "y caja."),
)

private val EN = listOf(
    page("BEZEL", "Turn it to", "move around.", "The button", "confirms."),
    page("GO BACK", "Press the", "button twice", "quickly to", "go back."),
    page("SWIPE", "Up: card", "Down: settings", "Sideways:", "Pokédex"),
    page("TOUCH", "Name: menu", "Pet: caress", "Hold it 3 s:", "release it"),
    page("BUTTONS", "Feed · Play", "Light · Clean", "Pick one and", "press."),
    page("THE CARD", "Battle and", "training,", "expeditions", "and the box."),
)

private val FR = listOf(
    page("LUNETTE", "Tournez pour", "vous déplacer.", "Le bouton", "confirme."),
    page("RETOUR", "Appuyez deux", "fois vite sur", "le bouton pour", "revenir."),
    page("GLISSEZ", "Haut: fiche", "Bas: réglages", "Côté:", "Pokédex"),
    page("TOUCHEZ", "Le nom: menu", "Créature: câlin", "3 s dessus:", "la relâcher"),
    page("BOUTONS", "Repas · Jeu", "Lampe · Bain", "Choisissez et", "appuyez."),
    page("LA FICHE", "Combat et", "entraînement,", "expéditions", "et la boîte."),
)

private val DE = listOf(
    page("LÜNETTE", "Drehen, um", "zu wählen.", "Der Knopf", "bestätigt."),
    page("ZURÜCK", "Knopf zweimal", "schnell", "drücken:", "zurück."),
    page("WISCHEN", "Hoch: Karte", "Runter: Optionen", "Seitlich:", "Pokédex"),
    page("TIPPEN", "Name: Menü", "Wesen: streicheln", "3 s halten:", "freilassen"),
    page("KNÖPFE", "Futter · Spiel", "Licht · Putzen", "Wählen und", "drücken."),
    page("DIE KARTE", "Kampf und", "Training,", "Expeditionen", "und Box."),
)

private val IT = listOf(
    page("GHIERA", "Girala per", "spostarti.", "Il tasto", "conferma."),
    page("INDIETRO", "Premi il tasto", "due volte", "di seguito per", "tornare."),
    page("SCORRI", "Su: scheda", "Giù: opzioni", "Di lato:", "Pokédex"),
    page("TOCCA", "Nome: menu", "Creatura: coccola", "3 s su di lei:", "liberarla"),
    page("TASTI", "Cibo · Gioco", "Luce · Pulizia", "Scegli e", "premi."),
    page("LA SCHEDA", "Lotta e", "allenamento,", "spedizioni", "e box."),
)

private val PT = listOf(
    page("O ARO", "Gire para", "mover.", "O botão", "confirma."),
    page("VOLTAR", "Aperte o botão", "duas vezes", "seguidas para", "voltar."),
    page("DESLIZE", "Cima: ficha", "Baixo: ajustes", "Ao lado:", "Pokédex"),
    page("TOQUE", "Nome: menu", "Bicho: carinho", "3 s nele:", "libertar"),
    page("BOTÕES", "Comer · Jogar", "Luz · Limpar", "Escolha e", "aperte."),
    page("A FICHA", "Batalha e", "treino,", "expedições", "e caixa."),
)

// In tp_set_language's order; Korean reads the English.
private val BY_LANGUAGE = listOf(ES, EN, FR, DE, IT, PT)

fun tips(language: Int): List<Tip> = BY_LANGUAGE.getOrElse(language) { EN }
