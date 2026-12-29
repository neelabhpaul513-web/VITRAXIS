package com.neelabh.omen

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Gemini image generation via the VITRAXIS Cloudflare backend. No image-provider keys live on-device. */
object ImageStudio {
    data class Plan(val prompt:String,val aspect:String,val title:String,val refuse:String="")
    class Result(val refused:Boolean,val message:String,val plan:Plan,val paths:List<String>,val meta:JSONObject,val keyed:Boolean)
    private val EDIT=Regex("^(?:please\\s+)?(?:(?:can|could) you\\s+)?(?:another(?: variation| one| version)?|again|try again|redo(?: it)?|new variation|regenerate|retry|make (?:it|them|this|that|the|him|her)\\b|turn (?:it|them|this|that)\\b|change (?:it|them|this|that|the)\\b|add\\b|remove\\b|replace\\b|put\\b|give (?:it|him|her|them)\\b|now (?:make|add|change|remove)\\b|same (?:but|image|picture|thing)\\b|keep\\b|but\\b|more\\b|less\\b|bigger\\b|smaller\\b|darker\\b|brighter\\b|lighter\\b|zoom\\b|wider\\b|landscape\\b|portrait\\b|square\\b|in (?:an? )?[a-z ]{3,24} style\\b|with\\b|without\\b)")
    private val NOT_EDIT=Regex("\\b(?:pdf|docx?|word|pptx?|powerpoint|presentation|slides?|excel|xlsx|spreadsheet)\\b")
    private val WIDE=Regex("\\b(?:landscape|wide|widescreen|panorama|panoramic|horizontal|16:9|banner|desktop wallpaper)\\b")
    private val TALL=Regex("\\b(?:portrait|vertical|9:16|phone wallpaper|mobile wallpaper|poster|story|full body)\\b")
    private val PEOPLE=Regex("\\b(?:person|man|woman|girl|boy|king|queen|knight|warrior|wizard|character|face|portrait|doctor|nurse|student)\\b")
    private val SCENE=Regex("\\b(?:landscape|scenery|city|mountains?|beach|forest|castle|battle|sunset|sunrise|skyline|village|ocean|sea|valley|desert|space|galaxy)\\b")
    private const val SYS="You are VITRAXIS Image Director. Turn the user's request into one vivid English image prompt of 40-90 words with subject, setting, composition, lighting, palette, mood and style. Preserve intent. Do not add readable text/logos unless asked. Refuse sexual content involving minors, explicit sexual content, graphic gore, hateful symbols or dangerous instructions. If previous prompt exists, apply only the requested change. Return only JSON: {\"refuse\":false,\"reason\":\"\",\"title\":\"3-6 words\",\"aspect\":\"square|portrait|landscape\",\"prompt\":\"...\"}"
    fun isEditRequest(q:String):Boolean { val s=q.trim().lowercase();return s.length in 3..200&&EDIT.containsMatchIn(s)&&!NOT_EDIT.containsMatchIn(s) }
    fun chips(aspect:String)="Make it more realistic|Make it anime style|Make it darker and moodier|"+(if(aspect=="landscape")"Make it portrait" else "Make it landscape")
    private fun aspect(q:String):String=when { WIDE.containsMatchIn(q.lowercase())->"landscape";TALL.containsMatchIn(q.lowercase())->"portrait";PEOPLE.containsMatchIn(q.lowercase())->"portrait";SCENE.containsMatchIn(q.lowercase())->"landscape";else->"square" }
    private fun localPlan(q:String,prev:JSONObject?):Plan=if(prev!=null) Plan(prev.optString("p")+", "+q,prev.optString("a","square"),prev.optString("t","Picture")) else Plan(q.trim()+", highly detailed, sharp focus, professional composition and lighting",aspect(q),q.trim().take(40).replaceFirstChar{it.uppercase()})
    private fun planWithAi(request:String,prev:JSONObject?,enhance:Boolean):Plan {
        val local=localPlan(request,prev);if(!enhance)return local
        return try {
            val context=(if(prev!=null)"PREVIOUS PROMPT: ${prev.optString("p")}\nPREVIOUS SHAPE: ${prev.optString("a")}\nREQUEST (change only): " else "REQUEST: ")+request
            val msgs=JSONArray().put(JSONObject().put("role","system").put("content",SYS)).put(JSONObject().put("role","user").put("content",context))
            val raw=Brain.txt(Brain.chat("managed",msgs,null,420));val j=JSONObject(raw.substring(raw.indexOf('{'),raw.lastIndexOf('}')+1))
            if(j.optBoolean("refuse")) return Plan("","square","",j.optString("reason","this request cannot be generated"))
            val p=j.optString("prompt").trim();if(p.length<8)local else Plan(p.take(900),j.optString("aspect",local.aspect),j.optString("title",local.title).take(60))
        } catch(_:Exception){local}
    }
    fun create(c:Context,groqKey:String,request:String,mode:Int,prevMeta:String?,progress:(String)->Unit):Result {
        val prefs=c.getSharedPreferences("omen",Context.MODE_PRIVATE)
        val previous=if(prevMeta.isNullOrBlank())null else try{JSONObject(prevMeta)}catch(_:Exception){null}
        val plan=if(mode==2) Plan(request.trim(),previous?.optString("a","square")?:"square","Custom description") else planWithAi(request,if(mode==1)previous else null,prefs.getBoolean("imgenhance",true))
        if(plan.refuse.isNotBlank())return Result(true,"I can't create that picture: ${plan.refuse}",plan,emptyList(),JSONObject(),true)
        progress("Generating with Gemini Image")
        val bytes=BackendClient.generateImage(plan.prompt,plan.aspect)
        val dir=File(c.cacheDir,"vitraxis-images").apply{mkdirs()};val file=File(dir,"vitraxis-${System.currentTimeMillis()}.png");file.writeBytes(bytes)
        val meta=JSONObject().put("p",plan.prompt).put("a",plan.aspect).put("t",plan.title).put("m","gemini-3.1-flash-image")
        return Result(false,"",plan,listOf(file.absolutePath),meta,true)
    }
    fun quick(c:Context,prompt:String):String { val r=create(c,"managed",prompt,0,null){};if(r.refused||r.paths.isEmpty())throw Exception(r.message);return r.paths[0] }
}
