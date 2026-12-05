package com.sira.menbarra.data;

public class Prompts {
    /**
     * A long, precise English prompt that asks an AI to generate Syrian-Arabic
     * "siras" (guessable words/phrases) with exactly one sira per line.
     */
    public static String sirasPrompt(String category, int count) {
        String cat = category == null || category.trim().isEmpty() ? "Syrian everyday life" : category.trim();
        int n = Math.max(10, Math.min(150, count));
        return "You are a senior Syrian Arabic dialect expert and party-game content designer.\n"
                + "I am building a social-deduction party game called \"Barra El-Sira\" (برا السيرة). In each round, all players\n"
                + "except one see a secret \"sira\" (a single common Arabic word). The outsider must blend in and finally guess it.\n\n"
                + "TASK\n"
                + "Generate exactly " + n + " siras for the category: \"" + cat + "\".\n\n"
                + "THE MOST IMPORTANT RULE\n"
                + "- Each sira MUST be EXACTLY ONE Arabic word. One word only. No spaces inside the line.\n"
                + "- The word must be extremely simple, easy, and known by everyone: children, adults, and grandparents.\n"
                + "- Use everyday concrete nouns that people see, eat, drink, use, or visit in daily life.\n"
                + "- No phrases, no sentences, no compound words, no names of people, no rare or poetic words.\n"
                + "- No abstract ideas (love, freedom, hope). Only things you can point at or describe easily.\n"
                + "- Prefer 2 to 4 Arabic letters when possible, and avoid difficult spelling.\n"
                + "- The word must fit the category, and must not be the category name itself.\n\n"
                + "LANGUAGE AND TONE\n"
                + "- Modern Syrian Levantine Arabic, the everyday language of Damascus and Aleppo.\n"
                + "- Common Syrian vocabulary (e.g. شاورما، كنافة، تاكسي، باص، مقهى، حمام، خبز، شاي).\n"
                + "- Arabic script only. No Latin letters, no Arabizi, no English.\n"
                + "- Family-friendly: no profanity, no sexual content, no politics, no sectarian or religious disputes.\n"
                + "- Do not use names of living political or religious figures.\n\n"
                + "OUTPUT RULES (STRICT)\n"
                + "- One word per line. Nothing else on the line.\n"
                + "- EXACTLY " + n + " lines.\n"
                + "- No numbering, no bullets, no dashes, no hashtags, no quotation marks, no commas, no explanations.\n"
                + "- No title, no introduction, no conclusion, no Markdown, no blank lines.\n"
                + "- No duplicate words and no near-duplicates.\n"
                + "- Do not mention the category name inside the items.\n"
                + "- If you cannot find enough one-word items, still output only one-word items; never switch to phrases.\n\n"
                + "EXAMPLES OF THE DESIRED STYLE (one word per line)\n"
                + "شاورما\n"
                + "كنافة\n"
                + "باص\n"
                + "تاكسي\n"
                + "مقهى\n"
                + "حمام\n"
                + "خبز\n"
                + "شاي\n"
                + "قط\n"
                + "ملعقة\n\n"
                + "FINAL INSTRUCTION\n"
                + "Now write exactly " + n + " simple Syrian-Arabic ONE-WORD siras for \"" + cat + "\".\n"
                + "Output only the words, one per line. Do not add any other text.";
    }

    public static String hokmPrompt(String mood, String topic, int count) {
        String m = mood == null || mood.trim().isEmpty() ? "عادية" : mood.trim();
        String t = topic == null || topic.trim().isEmpty() ? "متنوع" : topic.trim();
        int n = Math.max(3, Math.min(40, count));
        return "You are a senior Syrian Levantine Arabic comedy writer and party-game content designer.\n"
                + "I am building a social-deduction party game called \"Barra El-Sira\" (برا السيرة). At the end of each round,\n"
                + "the accused player receives a \"hokm\" (حكم): a short, funny dare or forfeit performed in front of everyone.\n\n"
                + "TASK\n"
                + "Generate exactly " + n + " hokm for:\n"
                + "- Mood: \"" + m + "\"\n"
                + "- Topic: \"" + t + "\"\n\n"
                + "THE TOPIC IS THE MOST IMPORTANT PART\n"
                + "- Every hokm MUST be clearly and specifically connected to the topic \"" + t + "\".\n"
                + "- Do NOT write generic dares that could fit any topic (e.g. \"قل اسمك بالمقلوب\", \"غنِّ أغنية\", \"قلد مذيعاً\").\n"
                + "- Use concrete situations, objects, places, people, food, slang and daily details related to \"" + t + "\".\n"
                + "- If the topic is \"متنوع\", rotate across these sub-topics: family, friends, work/study, embarrassing moments,\n"
                + "  acting/impersonation, food and drinks, travel and traffic, sports, technology and social media,\n"
                + "  personal questions, physical challenges.\n"
                + "- At least 70% of the items must mention or clearly imply a specific element of the chosen topic.\n\n"
                + "VARIETY OF FORMATS\n"
                + "Mix these formats, and never repeat the same idea twice:\n"
                + "1) Act or impersonate someone related to the topic.\n"
                + "2) Answer a spicy-but-safe question about the topic.\n"
                + "3) A short physical or skill challenge linked to the topic.\n"
                + "4) Tell a 20-second story from the topic.\n"
                + "5) Interact with another player in a scene about the topic.\n"
                + "6) Imitate a sound, accent or character from the topic.\n"
                + "7) Complete a sentence about the topic in a funny way.\n\n"
                + "RULES\n"
                + "- One short sentence, maximum about 16 Arabic words.\n"
                + "- Must be performable within 60 seconds using only what is available in the room.\n"
                + "- Modern Syrian Levantine dialect (Damascus/Aleppo), natural, playful and easy to understand.\n"
                + "- Family-friendly: no sexual content, no politics, no religion, no insults, no body-shaming,\n"
                + "  no dangerous physical acts, no alcohol, no removing clothes, no inappropriate touching.\n"
                + "- No duplicates and no near-duplicates.\n\n"
                + "MOOD GUIDANCE\n"
                + "- مضحكة: silly, playful, light teasing and funny voices.\n"
                + "- تحدي: skill, nerve, memory or willpower challenges.\n"
                + "- محرجة: awkward but safe social situations.\n"
                + "- جماعية: involves the whole group, teams, or two players together.\n\n"
                + "OUTPUT (STRICT)\n"
                + "Return ONLY valid JSON. No Markdown, no code fences, no explanation, no extra text.\n"
                + "Format:\n"
                + "{\"ahkam\":[{\"text\":\"نص الحكم\",\"mood\":\"" + m + "\"}]}\n"
                + "Exactly " + n + " objects. Each \"text\" is one Arabic sentence in Syrian dialect.\n"
                + "Now write exactly " + n + " hokm for mood \"" + m + "\" and topic \"" + t + "\".";
    }
}
