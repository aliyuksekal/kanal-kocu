package com.benim.kanalkocu.veri

/**
 * Instagram / TikTok ve yeni araçlar için istemler.
 * {ui}: arayüz dili (açıklamalar), {0}..: değerler. Paylaşılacak metinler içerik dilinde yazılır.
 */
object Istem2 {
    fun platformAdi(p: String) = when (p) { Hesaplar.IG -> "Instagram Reels"; Hesaplar.TT -> "TikTok"; else -> "YouTube Shorts" }

    /** Platforma özel kurallar (2026) */
    fun kurallar(p: String) = when (p) {
        Hesaplar.IG -> "Instagram rules (2026): a hard limit of 5 hashtags per Reel/post — never output more than 5. Captions are searchable: put the main keyword in the first line. " +
            "Reels are ranked on watch time, sends/shares per reach and saves. Original content is favoured over reposts/watermarked clips. Hook in the first 1-2 seconds."
        Hesaplar.TT -> "TikTok rules (2026): TikTok is a search engine — say and write the main keyword in on-screen text, caption and the first spoken sentence. " +
            "Use 3-6 relevant hashtags (one broad, the rest niche). Ranking depends on completion rate, rewatches, shares and comments. " +
            "Videos longer than 1 minute are eligible for Creator Rewards. Hook in the first second; avoid watermarks from other apps."
        else -> "YouTube Shorts rules: hook in the first 2 seconds, loopable ending, title keyword first, 3-5 hashtags."
    }

    const val video = """You are a top short-form video strategist for {0}. Watch this video carefully.
Channel niche: {1}. Content language (for everything that will be posted): {2}.
{3}
Return ONLY JSON:
{"ozet":"what happens in the video, 1-2 sentences in {ui}",
 "puan":0-100 viral potential,"puanNeden":"why, in {ui}",
 "kancalar":["3 on-screen hook texts for the first second, max 8 words, in {2}"],
 "aciklama":"ready-to-post caption in {2}: keyword-rich first line, 1-3 short lines, a question or call to action, NO hashtags inside",
 "hashtagler":["#tag", ...],
 "anahtarKelimeler":["search keywords to say/write on screen, in {2}"],
 "kapakAni":"best moment for the cover (mm:ss) and why, in {ui}",
 "ses":"what kind of sound/music fits (genre/mood, no specific copyrighted song), in {ui}",
 "ipuclari":["3 concrete edits that would raise retention, in {ui}"]}"""

    const val metin = """You are a top short-form video strategist for {0}.
Channel niche: {1}. Content language (for everything that will be posted): {2}.
{3}
The video is about: {4}
Return ONLY JSON:
{"kancalar":["5 on-screen hook texts for the first second, max 8 words, in {2}"],
 "aciklama":"ready-to-post caption in {2}: keyword-rich first line, 1-3 short lines, a question or call to action, NO hashtags inside",
 "hashtagler":["#tag", ...],
 "anahtarKelimeler":["search keywords to say/write on screen, in {2}"],
 "ipuclari":["3 concrete tips for this video, in {ui}"]}"""

    const val hashtag = """You are a hashtag and search researcher for {0}. Use Google Search to check what is current right now.
Topic: {1}. Audience region: {2}. Language of hashtags: {3}.
{4}
Return ONLY JSON:
{"gruplar":[{"ad":"one of: broad|mid|niche|trend","etiketler":[{"e":"#tag","pop":"high|medium|low","not":"short reason in {ui}"}]}],
 "set":["the best ready-to-use set within the platform limit"],
 "aramalar":["5 search phrases people type about this topic, in {3}"],
 "ipucu":"one practical tip in {ui}"}
Give 4 groups with 5-8 tags each. Do not invent fake trends; if unsure, mark pop as low."""

    const val trend = """You are a trend analyst for {0}. Use Google Search to find what is trending RIGHT NOW (this week) on {0}.
Creator niche: {1}. Region: {2}. Today: {3}.
Return ONLY JSON:
{"trendler":[{"baslik":"name of the trend in {ui}","tur":"one of: sound|format|topic|challenge","neden":"why it is hot, in {ui}",
 "nasil":"exactly how this creator can adapt it to the niche, in {ui}","durum":"one of: new|peak|fading","ornek":"example hook/title in the content language {4}"}],
 "not":"one line in {ui}: these are web-based estimates, check in the app before using a sound"}
Give 6-8 items, most relevant to the niche first. Never invent specific song names you are not sure about."""

    const val fikir = """You are a short-form content strategist for {0}. Creator niche: {1}. Content language: {2}.
{3}
Use Google Search for what currently works in this niche.
Return ONLY JSON: {"fikirler":[{"baslik":"video idea in {2}","kanca":"first-second hook in {2}","neden":"why it can go viral, in {ui}"}]}
Give 8 ideas, varied formats (tutorial, myth vs fact, POV, list, story)."""

    const val rakip = """Analyse the {0} creator "{1}" using Google Search (public info only).
My niche: {2}. Answer in {ui}.
Return ONLY JSON:
{"ozet":"who they are, size and style, 2 sentences","guclu":["what works for them"],"formatlar":["recurring video formats"],
 "uygula":["3 things I can adapt without copying"],"fark":["3 ways I can stand out"],"guven":"high|medium|low: how sure you are this is the right account"}"""

    fun kapak(platform: String, konu: String, yazi: String, tarz: String, dikey: Boolean, referans: Boolean): String =
        "Create a scroll-stopping ${if (dikey) "vertical 9:16" else "horizontal 16:9"} cover image (thumbnail) for a ${platformAdi(platform).replace("YouTube Shorts", if (dikey) "YouTube Shorts" else "YouTube")} video about: $konu. " +
            (if (yazi.isNotBlank()) "Put this exact short text on it in huge, bold, high-contrast, perfectly spelled letters: \"$yazi\". " else "Do not add any text. ") +
            "Style: $tarz. One clear focal subject, strong emotion or curiosity, bright saturated colours, clean background, depth. " +
            (if (dikey) "Keep the text and subject in the middle area; leave the top 15% and bottom 20% free for app buttons. " else "Keep the bottom-right corner free (video length badge). ") +
            (if (referans) "Use the attached photo as the main subject/reference and keep its identity. " else "") +
            "No logos, no watermarks, no brand names, no real celebrities."

    fun kocEk(p: String, hesap: String) = "\nThe user is currently working on their ${platformAdi(p)} account \"$hesap\". ${kurallar(p)} " +
        "If the user attaches a video or image, analyse it concretely (hook, pacing, text, retention) and give actionable fixes. " +
        "If the user shares a link, read it and use it."
}
