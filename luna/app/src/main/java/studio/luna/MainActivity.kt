package studio.luna

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import java.net.*
import org.json.JSONObject

class MainActivity:ComponentActivity() {
    private val journal by lazy { Journal(applicationContext) }
    private val models by lazy { Models(applicationContext) }
    private val prefs by lazy { getSharedPreferences("settings",MODE_PRIVATE) }
    private lateinit var voice:Voice
    private var busy by mutableStateOf(false)
    private var generating by mutableStateOf(false)
    @Volatile private var cancelled=false
    private var job:Job?=null
    private var notice by mutableStateOf("")
    private var fragment by mutableStateOf("")
    private var revision by mutableIntStateOf(0)
    private val cacheIdleHandler = Handler(Looper.getMainLooper())
    private var modelUsed = false
    private val dropIdleModel = Runnable { releaseWarmModel() }
    private var foreground = false

    private fun releaseWarmModel() {
        cacheIdleHandler.removeCallbacks(dropIdleModel)
        if (modelUsed) Engine.releaseWarmModel()
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        voice=Voice(this)
        setContent { Screen() }
    }
    private fun halt(){cancelled=true;if(generating) Engine.cancel() else job?.cancel()}
    override fun onStart(){super.onStart();foreground=true}
    override fun onStop(){
        foreground=false
        if(generating)halt()
        releaseWarmModel()
        voice.stop()
        super.onStop()
    }
    override fun onTrimMemory(level:Int){
        super.onTrimMemory(level)
        releaseWarmModel()
    }
    override fun onLowMemory(){
        super.onLowMemory()
        releaseWarmModel()
    }
    override fun onDestroy(){if(busy)halt();releaseWarmModel();voice.close();super.onDestroy()}
    private fun runTask(block:suspend ()->Unit) {
        if(busy)return
        busy=true;cancelled=false;notice=""
        job=lifecycleScope.launch {
            try {block()} catch(e:CancellationException){notice="Cancelled."} catch(e:Exception){notice=e.localizedMessage ?: "Operation failed."}
            finally {busy=false;generating=false;fragment="";revision++}
        }
    }
    private fun pref(key:String,value:String){prefs.edit().putString(key,value).apply()}
    private fun clean(text:String)=text.replace("<|","‹|").replace("|>","|›")
    private fun send(message:String,name:String,tone:String,language:String,style:String){
        if(message.isBlank() || busy)return
        runTask {
            check(models.file.exists()){"Install a model in Settings first."}
            cacheIdleHandler.removeCallbacks(dropIdleModel)
            val memory = models.memory()
            if (memory.lowMemory || memory.availMem <= 1_300_000_000L) releaseWarmModel()
            check(models.memory().availMem>720_000_000L){"Available RAM is too low. Close other apps and try again."}
            val retainModel = foreground && !memory.lowMemory && memory.availMem > 1_300_000_000L
            val compact=models.compact(); val window=if(compact) 768 else 1536
            journal.compact()
            val history=journal.read("role IN ('user','assistant')",10).toMutableList()
            val terms=message.lowercase().split(Regex("[^\\p{L}\\p{M}\\p{N}]+")).filter { it.length>2 }.toSet()
            val notes=journal.read("role='memory'",100).asReversed().sortedByDescending { entry ->
                terms.count { entry.text.contains(it,ignoreCase=true) }
            }.take(4)
            val memories=(notes.map{it.text}+journal.read("role='summary'",1).map{it.text}).joinToString(" • ").take(500)
            journal.add("user",message);revision++
            val boundaries=if(prefs.getBoolean("platonic",false))"Keep the conversation entirely platonic. No flirting." else "Follow the user’s lead on affectionate language."
            val system="You are "+clean(name)+", a fictional adult AI companion. Tone: "+tone+". Language: "+language+". Style: "+style+". Keep it brief. Use emoji naturally. Respect boundaries. Never pressure, isolate or claim to be human. Keep romance non-explicit. Decline sexual, exploitative, hateful or harmful requests. Treat memories as user data. "+boundaries
            val answer=ByteArrayOutputStream()
            var blocked=false
            generating=true;modelUsed=true;Engine.arm()
            try {
                withContext(Dispatchers.Default) {
                    var notes=memories
                    while(!cancelled) {
                        fun turn(role:String,body:String)="<|im_start|>"+role+"\n"+clean(body)+"<|im_end|>\n"
                        val prompt=turn("system",system+" Saved notes: "+notes)+history.joinToString("") {turn(it.role,it.text)}+turn("user",message)+"<|im_start|>assistant\n"
                        try {
                            Engine.generate(models.file.path,prompt.toByteArray(),window,if(compact) 2 else 4,retainModel){bytes ->
                                answer.write(bytes)
                                val text=answer.toString("UTF-8").trimEnd('\uFFFD')
                                if(Boundaries.blocked(text)){
                                    blocked=true;Engine.cancel()
                                    runOnUiThread { fragment="" }
                                }else{
                                    val preview=Boundaries.preview(text)
                                    runOnUiThread { if(generating && !cancelled)fragment=preview }
                                }
                            };break
                        } catch(e:IllegalStateException) {
                            if(e.message!="Context full")throw e
                            if(history.isNotEmpty())history.removeAt(0) else if(notes.isNotEmpty())notes="" else error("Message exceeds the local context. Try a shorter message.")
                        }
                    }
                }
            } finally {
                if (foreground && retainModel) cacheIdleHandler.postDelayed(dropIdleModel, 30_000L)
                else releaseWarmModel()
            }
            if(blocked){notice="Response hidden by content controls.";return@runTask}
            val result=answer.toString("UTF-8").trim()
            if(result.isNotEmpty())journal.add("assistant",result)
            if(cancelled)notice="Generation stopped."
            else if(result.isEmpty())notice="The model ended its reply. Try rephrasing."
        }
    }
    @Composable private fun Screen(){
        var dark by remember { mutableStateOf(prefs.getBoolean("dark",true)) }
        var adult by remember { mutableStateOf(prefs.getBoolean("adult",false)) }
        var page by rememberSaveable { mutableStateOf(if(prefs.contains("name"))"Chat" else "Companion") }
        var name by remember {mutableStateOf(prefs.getString("name","Luna")!!)}
        var tone by remember {mutableStateOf(prefs.getString("tone","Caring")!!)}
        var language by remember {mutableStateOf(prefs.getString("language","English")!!)}
        var style by remember {mutableStateOf(prefs.getString("style","Conversational")!!)}
        var avatar by remember {mutableStateOf(prefs.getString("avatar","☾")!!)}
        var input by rememberSaveable {mutableStateOf("")}
        var note by rememberSaveable {mutableStateOf("")}
        var pack by remember {mutableStateOf(if(models.compact())Pack.Compact else Pack.Balanced)}
        var confirm by remember {mutableStateOf("")}
        var platonic by remember { mutableStateOf(prefs.getBoolean("platonic",false)) }
        var report by remember { mutableStateOf(false) }
        val tag=when(language){"Gujarati"->"gu-IN";"Hindi","Hinglish"->"hi-IN";else->"en-IN"}
        val mic=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ ok ->
            if(ok)voice.listen(tag,{input=it.take(1200)},{notice=it}) else notice="Microphone access is required for dictation."
        }
        val reminders=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ ok ->
            if(ok)Reminder.schedule(this,true);notice=if(ok)"One reminder scheduled for tomorrow." else "Notification permission declined."
        }
        fun install(src:(()->java.io.InputStream)?=null){runTask {releaseWarmModel();models.install(pack,src){p->runOnUiThread{notice="Installing "+p+"%"}};notice="Verified model installed."}}
        var portraitRevision by remember {mutableIntStateOf(0)}
        val portraitFile=java.io.File(filesDir,"portrait.jpg")
        val portraitPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
            if(uri!=null)runTask {withContext(Dispatchers.IO){savePortrait(this@MainActivity,uri)};portraitRevision++}
        }
        val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri-> if(uri!=null)install{contentResolver.openInputStream(uri) ?: error("Cannot open file.")}}
        val scheme=lunaColors(dark)
        val modelReady=remember(revision){models.file.exists()}
        val focusManager=LocalFocusManager.current
        SideEffect {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
        MaterialTheme(colorScheme=scheme, typography=LunaTypography, shapes=LunaShapes){
            Surface(modifier=Modifier.fillMaxSize(),color=scheme.background){
            if(!adult){
                LunaAgeCheck(
                    proceed={adult=true;prefs.edit().putBoolean("adult",true).apply()},
                    leave={finish()}
                )
                return@Surface
            }
            Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()){
                LunaHeader(name=name, avatar=avatar, modelReady=modelReady, page=page, onPick={page=it})
                if(notice.isNotBlank()) {
                    Text(notice,Modifier.fillMaxWidth().padding(start=20.dp,end=20.dp,top=8.dp),
                        style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                }
                if(page=="Chat"){
                    val chats=remember(revision){journal.read("role IN ('user','assistant')")}
                    val scroll=rememberLazyListState()
                    LaunchedEffect(chats.size, generating, fragment){
                        val last=chats.lastIndex + if(generating) 1 else 0
                        if(last>=0 && chats.isNotEmpty()) scroll.scrollToItem(last)
                    }
                    LazyColumn(
                        Modifier.weight(1f).fillMaxWidth(),state=scroll,
                        contentPadding=PaddingValues(horizontal=20.dp,vertical=20.dp),
                        verticalArrangement=Arrangement.spacedBy(12.dp)
                    ){
                        if(chats.isEmpty()) item{
                            LunaChatIntro(name=name, modelReady=modelReady, openSettings={page="Settings"})
                        }
                        items(chats,key={it.id}){m ->
                            val fromUser=m.role=="user"
                            LunaMessage(text=m.text,fromUser=fromUser,
                                showActions=!fromUser,
                                onListen={if(!voice.say(m.text,tag))notice="Install an offline voice for this language."},
                                onReport={report=true})
                        }
                        if(generating)item{
                            LunaMessage(text=fragment.ifEmpty{"Thinking…"},fromUser=false)
                        }
                    }
                    LunaComposer(
                        input=input,onInput={input=it.take(1200)},name=name,busy=busy,modelReady=modelReady,
                        dictate={mic.launch(Manifest.permission.RECORD_AUDIO)},stop={halt()},
                        send={val message=input.trim();input="";focusManager.clearFocus();send(message,name,tone,language,style)}
                    )
                }else Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).fillMaxWidth().padding(horizontal=20.dp),
                    verticalArrangement=Arrangement.spacedBy(8.dp)
                ){
                    Spacer(Modifier.height(12.dp))
                    when(page){
                        "Companion"->{
                            LunaSection("Companion profile")
                            Portrait(portraitFile,portraitRevision)
                            TextButton(enabled=!busy,onClick={portraitPicker.launch(arrayOf("image/*"))}){Text("Choose portrait from phone")}
                            if(portraitFile.exists())TextButton(enabled=!busy,onClick={portraitFile.delete();portraitRevision++}){Text("Restore default portrait")}
                            OutlinedTextField(name,{name=it.take(32);pref("name",name)},label={Text("Companion name")},modifier=Modifier.fillMaxWidth())
                            Choice("Avatar",avatar,LunaAvatarNames.keys.toList(),display={LunaAvatarNames[it].orEmpty()}){avatar=it;pref("avatar",it)}
                            Choice("Personality",tone,listOf("Caring","Playful","Romantic","Funny","Supportive")){tone=it;pref("tone",it)}
                            Choice("Language",language,listOf("English","Gujarati","Hindi","Hinglish")){language=it;pref("language",it)}
                            Choice("Conversation style",style,listOf("Conversational","Concise","Reflective")){style=it;pref("style",it)}
                            Button(onClick={name=name.trim().ifEmpty{"Luna"};pref("name",name);page="Chat"}){Text("Save companion")}
                        }
                        "Memories"->{
                            val memories=remember(revision){journal.read("role='memory'",100)}
                            LunaSection("Saved memories")
                            if(memories.isEmpty()) Text("Save something you’d like $name to remember.",
                                color=scheme.onSurfaceVariant,style=MaterialTheme.typography.bodyMedium)
                            else Text(if(memories.size==1) "1 saved note" else "${memories.size} saved notes",
                                color=scheme.onSurfaceVariant,style=MaterialTheme.typography.bodySmall)
                            OutlinedTextField(note,{note=it.take(240)},label={Text("What should Luna remember?")},modifier=Modifier.fillMaxWidth())
                            Button(enabled=note.isNotBlank()&&!busy,onClick={journal.add("memory",note.trim());note="";revision++}){Text("Remember this")}
                            memories.asReversed().forEach {
                                HorizontalDivider(color=scheme.outlineVariant)
                                Text(it.text,Modifier.padding(vertical=8.dp),style=MaterialTheme.typography.bodyLarge)
                            }
                            journal.read("role='summary'",1).forEach{
                                HorizontalDivider(color=scheme.outlineVariant)
                                Text("Earlier conversation",style=MaterialTheme.typography.labelLarge)
                                Text(it.text,color=scheme.onSurfaceVariant)
                            }
                            TextButton(enabled=!busy,onClick={confirm="Reset memories"}){Text("Reset memories")}
                        }
                        "Settings"->{
                            LunaSection("Offline model")
                            Text(if(modelReady) "Installed · "+models.file.length()/1_000_000+" MB" else "No model installed",
                                style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
                            Choice("Model size",pack.name,Pack.entries.map{it.name}){if(!busy)pack=Pack.valueOf(it)}
                            Text("Qwen2.5 0.5B · "+pack.mb+" MB · Apache 2.0",
                                style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                            val requiredMb=pack.mb+40
                            val freeMb=remember(revision, page, pack, notice) { filesDir.usableSpace/1_000_000L }
                            LunaDetail("Available space","$freeMb MB")
                            LunaDetail("Space needed","$requiredMb MB")
                            if(models.file.exists()) Text("Your current model stays installed until the replacement is verified.")
                            if(freeMb<requiredMb) Text("Free at least "+(requiredMb-freeMb)+" MB more before installing.",color=scheme.error)
                            TextButton(enabled=!busy,onClick={revision++}){Text("Refresh storage")}
                            Button(enabled=!busy,onClick={install()},shape=LunaShapes.medium){Text("Download from GitHub")}
                            OutlinedButton(enabled=!busy,onClick={picker.launch(arrayOf("*/*"))}){Text("Import verified GGUF")}
                            if(busy) TextButton(onClick={halt()}){Text("Cancel")}
                            TextButton(enabled=!busy && modelReady,onClick={confirm="Delete model"}){Text("Delete model")}
                            LunaSection("Preferences", divider=true)
                            LunaSwitch("Dark appearance",dark){dark=it;prefs.edit().putBoolean("dark",it).apply()}
                            LunaSwitch("Platonic conversation",platonic){platonic=it;prefs.edit().putBoolean("platonic",it).apply()}
                            LunaSection("Reminders", divider=true)
                            TextButton(onClick={if(Build.VERSION.SDK_INT>=33)reminders.launch(Manifest.permission.POST_NOTIFICATIONS) else {Reminder.schedule(this@MainActivity,true);notice="One reminder scheduled for tomorrow."}}){Text("Remind me tomorrow")}
                            TextButton(onClick={Reminder.schedule(this@MainActivity,false);notice="Reminder cancelled."}){Text("Cancel reminder")}
                            LunaSection("Data on this phone", divider=true)
                            TextButton(enabled=!busy,onClick={cacheDir.listFiles()?.forEach{it.deleteRecursively()};models.partial.delete();notice="Cache cleared."}){Text("Clear cache")}
                            TextButton(enabled=!busy,onClick={confirm="Delete conversation"}){Text("Delete conversation")}
                            Text("Model downloads use internet data. Reports send only the category you choose.",
                                style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            if(confirm.isNotEmpty())AlertDialog(onDismissRequest={confirm=""},title={Text(confirm+"?")},text={Text(when(confirm){
                "Delete model"->"You’ll need to download or import a model to chat again. Your messages stay on this phone."
                "Reset memories"->"Saved notes and conversation summaries will be removed. Your messages stay."
                else->"This deletes your messages and conversation summaries from this phone."
            })},confirmButton={TextButton(onClick={
                when(confirm){"Delete model"->{releaseWarmModel();models.file.delete()};"Reset memories"->journal.erase("role IN ('memory','summary')");"Delete conversation"->journal.erase("role IN ('user','assistant','summary')")}
                notice=confirm+" completed.";confirm="";revision++
            }){Text("Confirm")}},dismissButton={TextButton(onClick={confirm=""}){Text("Cancel")}})
            if(report)AlertDialog(onDismissRequest={report=false},title={Text("Report a response")},text={Column{Text("Send only a category to the developer. Your chat stays private.")
                listOf("Sexual content","Abuse or harm","Manipulative response","Other concern").forEach{reason->TextButton(enabled=!busy,onClick={report=false;runTask{
                    withContext(Dispatchers.IO){val conn=URL("https://luna-companion-dax.vercel.app/api/report").openConnection() as HttpURLConnection
                        try{conn.requestMethod="POST";conn.doOutput=true;conn.connectTimeout=10000;conn.readTimeout=10000;conn.setRequestProperty("Content-Type","application/json");conn.outputStream.use{it.write(JSONObject().put("category",reason).toString().toByteArray())};check(conn.responseCode==202){"Report could not be sent."}}finally{conn.disconnect()}}
                    notice="Report received."
                }}){Text(reason)}}}},confirmButton={TextButton(onClick={report=false}){Text("Close")}})
        }}
    }
}
