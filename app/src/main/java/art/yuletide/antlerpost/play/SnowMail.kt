package art.yuletide.antlerpost.play

import kotlin.math.*

/** A turn at the post office is an interlude. Deliveries, friends and the
 * completed concert are never manufactured or consumed in this room. */
internal class SnowMail(private val p:Post){
    companion object {
        const val START=0
        const val REPEAT=1
        const val LEAVE=2
        const val LAST=3
        const val RETRY=4
        val emblem=V(.0,.178,.539)
        val cup=V(.249,-.094,.538)
        val weight=V(-.242,-.091,.536)
        val pen=V(-.004,-.091,.529)
        val lamps=listOf(V(.292,.099,.554),V(-.292,.099,.554),V(.0,-.43,.541))
        val paper=V(.111,-.103,.516)
        // Presents in the well below the counter. Their colours follow the
        // same eight families as the cubbies above. Positions are in sled space.
        val boxes=listOf(V(.186,-.265,.604),V(.064,-.284,.571),V(-.026,-.296,.584),
            V(-.141,-.266,.616),V(-.231,-.285,.533),V(.334,-.279,.507),
            V(-.340,-.267,.514),V(-.334,-.173,.501))
        fun shelf(i:Int)=V((1.5-i%4)*.134762,if(i<4).0733 else -.0467,.564)
        private val soundMap=intArrayOf(-12,-8,-5,0,-10,-5,-3,4)
        private val companion=intArrayOf(1,5,0,4,3,3)
        private val root=intArrayOf(0,-5,-3,-8,-12,-5)
        private val options=arrayOf("0145","2637")

        private val objectKeys=listOf("warmCup","postScale","quill","paperStack")
    }
    enum class Step { QUIET, CALL, YOURS, DUET, SENT }
    var step=Step.QUIET; private set
    val active get()=step!=Step.QUIET
    var turn=0;private set
    var saved="";private set
    var previous:BellSong?=null;private set
    var call=BellSong.invitation(0,null);private set
    var foreign=false;private set
    var replaying=false;private set
    var matched=false;private set
    var answer="";private set
    var cursor=0;private set
    var front=false;private set
    var noticedAt=-1000.0;private set
    var openedAt=-1000.0;private set
    var changedAt=-1000.0;private set
    val age get()=p.time-changedAt
    val voice get()=call.voice
    val sender get()=WinterPost.animals[voice]
    val nextAnimal get()=turn%WinterPost.animals.size
    val nextSender get()=WinterPost.animals[nextAnimal]
    val garland=Garland(p,this)
    private val spacing=DoubleArray(4)
    private var revisit=false
    private var question=""
    val prompt get()=if(foreign)"有人把一小段旋律寄给了你。" else question
    val response get()=if(replaying)"雪镇还记得，你上次唱给它的歌。" else WinterPost.answer(voice,matched)
    private var gaps=""
    private var due=0.0
    private var lastAnswer=-10.0
    private var score=call
    private val pressed=DoubleArray(8){-1000.0}
    private val accents=DoubleArray(2){-1000.0}
    private val eggs=DoubleArray(6){-1000.0}
    var recentKey=-1;private set
    var last=-1000.0;private set
    var note="";private set
    var topic=-1; private set
    private fun say(i:Int,s:String){topic=i;note=s;noticedAt=p.time}
    private var musicBox=""
    private var repeatIndex=0
    private var unroll=0.0
    private var notes=""
    val sample get()=notes
    // The letters are safe to browse. Only a deliberate call to this action
    // can dispatch a present. An already lit window simply plays its phrase.
    val selected get()=if(!active&&!studio.posing&&topic in 0..7&&canOpen())topic else -1
    fun useAddress(i:Int):Boolean {
        if(i !in 0..7||selected!=i)return false
        if(p.lit[i]){
            if(!p.canRepeat())return false
            p.tap("house$i")
            return true
        }
        if(p.phase!=Phase.READY)return false
        p.stopFinding()
        clear()
        p.tap("house$i")
        return p.phase==Phase.ASSIST
    }
    var partyAt=-1000.0;private set
    private var gathered=0
    var guideFrom=-1;private set
    var guideTo=-1;private set
    private var called=-1000.0
    val guideAge get()=p.time-called
    val guiding get()=guideFrom>=0 && guideAge<3.83 && !studio.posing && !active && !p.inConcert
    private fun hush(){guideFrom=-1;guideTo=-1}
    private fun whistle(side:Int){
        if(!canOpen()||studio.posing||guideAge<.342)return
        guideFrom=side;called=p.time
        val visit=when(side){
            0->listOf(0,4,1,5,2,6,3,7)
            1->listOf(3,7,2,6,1,5,0,4)
            else->listOf(5,6,4,7,1,2,0,3)
        }
        guideTo=if(studio.invited&&!studio.printed)-1 else visit.firstOrNull{!studio.read(it)}?:-1
        p.sound(if(side==2)"boop" else "glass",lamps[side]*Town.WORLD,.39,if(side==1)1.166 else .92)
        p.sound("robin",(if(guideTo<0)Photograph.camera else shelf(guideTo))*Town.WORLD,.484,1.077)
        say(13,when{
            guideTo>=0->"啾！"+Photograph.homes[guideTo]+"的信还没拆呢。"
            studio.printed->"小声点，知更鸟在模仿快门。咔嚓！"
            else->"啾！邮差到啦。跟我去找相机！"
        })
        if(guideTo<0&&studio.printed)p.sound("snapphoto",Photograph.camera*Town.WORLD,.32,1.49)
    }
    private var repriseIndex=-1
    private var repriseScale=1.0
    private val lifted=DoubleArray(2){-1000.0}
    fun lift(i:Int)=if(p.inConcert)pulse(p.time-lifted[i],.288) else .0
    val answering get()=p.inConcert && previous!=null && p.songTime<Town.cueAt(1)
    val studio=Photograph(p)
    private val illustration=PostOfficeArt(p,this)
    val heart get()=if(step==Step.DUET)min(1.0,age/1.02) else if(step==Step.SENT)1.0 else 0.0
    val glowKey get()=when {
        step==Step.YOURS && p.time-max(changedAt,lastAnswer)>2.35 -> call.key(answer.length)
        else->-1
    }
    val focusSide get()=if(glowKey>=0)BellSong.side(glowKey) else -1
    fun since(i:Int)=p.time-pressed[i]
    fun sideAge(i:Int)=p.time-accents[i]
    fun sinceProp(i:Int)=p.time-eggs[i]
    fun recent(i:Int)=since(i)<1.32
    fun popAt(i:Int):Double {
        val hit=pulse(since(i),.41)
        val lead=if(i==glowKey).48+.29*sin(p.time*5.3) else .0
        val hover=if(active).088+.079*cos(p.time*3.37-i*1.1) else .0
        return max(hit,max(lead,hover))
    }
    fun restore(s:String){
        if(s.length !in 8..22)return
        val count=s.substringBefore(':')
        if(count.any{it !in '0'..'9'} || count.startsWith('0'))return
        val n=count.toIntOrNull()?:return
        if(n !in 1..999999)return
        val song=BellSong.read(s.substringAfter(':',""))?:return
        previous=song;turn=n;saved="$turn:"+song.code
    }
    fun clear(){
        garland.quiet();revisit=false
        hush();called=-1000.0
        step=Step.QUIET;note="";notes="";musicBox="";recentKey=-1;last=-1000.0
        accents.fill(-1000.0);pressed.fill(-1000.0);eggs.fill(-1000.0)
        gathered=0;partyAt=-1000.0;repriseIndex=-1;studio.clear();topic=-1
        answer="";gaps="";foreign=false;replaying=false;matched=false
    }
    private fun canOpen()=p.atRest&& !p.ride.moving
    private fun phase(value:Step){step=value;changedAt=p.time;cursor=0}
    private fun start(song:BellSong,guest:Boolean=false,practice:Boolean=false):Boolean{
        if(studio.waiting || !active && !canOpen())return false
        p.stopFinding();hush();studio.clear();topic=-1
        garland.quiet();spacing.fill(.0)
        if(!practice)question=WinterPost.question(turn)
        revisit=practice
        call=song;foreign=guest;replaying=false;matched=false
        note="";answer="";gaps="";musicBox="";lastAnswer=-10.0
        last=-1000.0;partyAt=-1000.0
        pressed.fill(-1000.0);accents.fill(-1000.0)
        p.sound("stop",Z,1.0,1.0)
        p.sound("flutter",if(front)Post.home else emblem*Town.WORLD,.39,1.12)
        openedAt=p.time
        phase(Step.CALL);due=p.time+.91
        return true
    }
    fun received(code:String):Boolean {
        val incoming=BellSong.read(code)?:return false
        if(!canOpen())return false
        front=false;return start(incoming,true)
    }
    fun seated(key:Int):Boolean{
        val inSeat= !active && (key==START||key==LAST)
        if(inSeat && (!canOpen() || key==LAST && previous==null))return false
        if(inSeat)front=true
        return command(key)
    }
    fun command(key:Int):Boolean{
        return when(key){
            START->if(active && step!=Step.SENT)false else start(BellSong.invitation(turn,previous))
            REPEAT->when(step){
                Step.CALL,Step.YOURS->start(call,foreign,revisit)
                Step.SENT->{garland.resetMoment();duet(score);true}
                else->false
            }
            LEAVE->{
                if(!active){clear();return true}
                p.sound("stop",Z,1.0,1.0)
                p.sound("pluck",Post.home,.31,.92)
                garland.quiet();phase(Step.QUIET);note="";topic=-1;recentKey=-1;last=-1000.0
                pressed.fill(-1000.0);accents.fill(-1000.0)
                true
            }
            LAST->{
                val old=previous?:return false
                if(!canOpen())return false
                clear();p.stopFinding();musicBox="";call=old;answer=old.tune;foreign=false
                openedAt=p.time;replaying=true;matched=false;duet(old);true
            }
            RETRY->if(step==Step.SENT && !replaying)start(call,foreign,true) else false
            5,6->if(step==Step.YOURS){side(key-5);true}else false
            else->false
        }
    }
    fun side(side:Int){
        if(side !in 0..1||step!=Step.YOURS)return
        val i=call.key(answer.length)
        val k=if(BellSong.side(i)==side)i else options[side][(voice+answer.length)%4]-'0'
        write(k)
    }
    /** Sky bells choose the nearest note on their side. The physical grid
     * doubles as eight playable keys, which also change the timbre. */
    private fun ring(key:Int,gain:Double=.68,companionKey:Int=-1){
        val t=p.time
        recentKey=key;last=t;pressed[key]=t;accents[BellSong.side(key)]=t
        val rate=2.0.pow(soundMap[key]/12.0)
        val at=if(front && active)p.ride.hand(BellSong.side(key)) else shelf(key)*Town.WORLD
        p.sound("railkey$key",at,gain,rate)
        if(companionKey>=0) {
            val lead=companion[companionKey]
            val pitch=if(soundMap[key]>=-3)soundMap[key]-12 else soundMap[key]+12
            p.sound("railkey$lead",if(front)Post.home else emblem*Town.WORLD,.35,2.0.pow(pitch/12.0))
        }
    }
    private fun write(key:Int){
        if(step!=Step.YOURS || p.time-lastAnswer<.092)return
        if(answer.isNotEmpty()){
            spacing[answer.length-1]=p.time-lastAnswer
            gaps+=BellSong.beat(p.time-lastAnswer)
        }
        lastAnswer=p.time;answer+=('0'+key)
        ring(key,.77)
        if(answer.length==call.tune.length){
            val song=BellSong(voice,answer,gaps)
            matched=call.sides==song.sides
            previous=song
            garland.receive(spacing)
            // Revisiting a different sender keeps the next unplayed letter.
            // Opening the next one directly at its hook counts just once.
            if(!revisit || !foreign && turn<6 && voice==nextAnimal){
                turn=if(turn>=999999)6 else turn+1
            }
            if(turn==0)turn=6
            saved="$turn:"+song.code
            duet(song)
        }
    }
    private fun duet(song:BellSong){
        score=song
        phase(Step.DUET);due=p.time+.542
    }
    private fun prop(i:Int){
        if(sinceProp(i)<.48)return
        if(!active){front=false;hush()}
        topic=8+i;noticedAt=p.time
        eggs[i]=p.time
        if(i<3 && !active)gathered=gathered or (1 shl i)
        if(gathered==7 && !studio.posing){
            partyAt=p.time;gathered=0
            p.sound("together",emblem,.46,1.0)
        }
        note=when(i){
            0->{p.sound("poof",cup,.54,1.428);p.sound("glass",cup,.36,1.498);"杯子里的棉花糖，长耳朵了！"}
            1->{p.sound("bumper",weight,.45,.93);p.sound("starwake",weight,.54,1.3348);"今天的信，重三颗星星。"}
            2->{
                p.sound("flutter",pen,.38,1.106)
                musicBox=notes.takeLast(4).ifEmpty {previous?.tune?:"1327"}
                repeatIndex=0;unroll=p.time+.29
                if(notes.isEmpty())"羽毛笔在唱歌。划过信封，再来找它。" else "你弹的这几下，羽毛笔记住了。"
            }
            3->{if(active)return;command(START);return}
            else->{partyAt=-1000.0;gathered=0;studio.take();studio.cue}
        }
    }
    /** Handle only cabinet actions while browsing. During a letter, monopolise
     * the musical inputs so that no route can advance underneath an answer. */
    fun input(key:String):Boolean{
        if(key=="stocking"||key.startsWith("rhyme")){
            if(active||!canOpen()||studio.waiting)return true
            val i=key.drop(5).toIntOrNull()
            if(key=="stocking"){
                if(garland.performing||sinceProp(5)<.46)return true
                eggs[5]=p.time
                hush();studio.clear();musicBox="";partyAt=-1000.0;front=false
                if(garland.count==6){
                    partyAt=p.time;garland.carillon()
                    say(14,"六件挂饰一齐响了，抬头看！")
                }else{
                    val next=(0..5).first{!garland.has(it)}
                    p.sound("flutter",Garland.sock*Town.WORLD,.447,1.272)
                    p.sound("glass",Garland.hook[next]*Town.WORLD,.361,1.26)
                    say(14,if(garland.count==0)"敲对左右，朋友会送你一件挂饰。" else WinterPost.animals[next]+"在等你。点桌沿下发亮的小星星。")
                }
            }else if(i!=null && i in 0..5){
                front=false
                if(start(BellSong.invitation(i,null),false,true))question=WinterPost.question(i)
            }
            return true
        }
        val k=if(key.startsWith("replyNote"))key.drop(9).toIntOrNull()?:-1 else -1
        val box=if(key.startsWith("giftBox"))key.drop(7).toIntOrNull()?:-1 else -1
        val lamp=when(key){"porch0"->0;"porch1"->1;"brass"->2;else->-1}
        if(key=="scout"){
            if(guiding && guideAge>=.87)input(if(guideTo>=0)"replyNote$guideTo" else "camera")
            return true
        }
        if(lamp>=0){
            if(!active)whistle(lamp)
            else if(lamp<2&&step==Step.YOURS)side(lamp)
            else command(REPEAT)
            return true
        }
        if(studio.waiting&&(k>=0||box>=0||key in objectKeys||key=="postWing"))return true
        if(active){
            when{
                key=="camera"->{eggs[4]=p.time;p.sound("lock",Photograph.camera*Town.WORLD,.31,1.116);say(12,"收好这封信，我们就能拍照啦。")}
                box in 0..7->write(box)
                key=="nose"||key=="tree"||key=="parcel"||key=="reply"->command(LEAVE)
                key=="postWing"||key=="paperStack"->command(if(step==Step.SENT)START else REPEAT)
                key=="quill"->command(if(step==Step.SENT&&!replaying)RETRY else REPEAT)
                key=="warmCup"||key=="postScale"->prop(if(key=="warmCup")0 else 1)
                key=="toTown"->command(LEAVE)
                k in 0..7->write(k)
                key=="tug0"||key=="tug1"->side(key.last()-'0')
                key.startsWith("railGem")->side(if(p.rail.slot(p.rail.key(key).coerceIn(0,7))<4)0 else 1)
            }
            return true
        }
        if(key=="camera"){
            if(canOpen()&&!studio.waiting)prop(4)
            return true
        }
        if(box in 0..7){
            if(canOpen() && since(box)>=.124){
                hush();musicBox="";ring(box)
                p.sound("poof",boxes[box]*Town.WORLD,.33,1.02+.06*box)
                say(box,studio.open(box,true))
            }
            return true
        }
        if(key=="postWing"){front=false;command(START);return true}
        val i=objectKeys.indexOf(key)
        if(i>=0){if(canOpen())prop(i);return true}
        if(k !in 0..7)return false
        if(!canOpen()||since(k)<.074)return true
        hush()
        if(k==recentKey && since(k) in .074.. .60 && p.lit[k] && p.canRepeat() && musicBox.isEmpty()){
            note="";return false
        }
        musicBox=""
        notes=(notes+('0'+k)).takeLast(4)
        ring(k);say(k,studio.open(k))
        return true
    }

    fun caption(back:Boolean):String{
        if(p.inConcert)return "听，雪镇在唱歌"
        if(back && !active){
            if(studio.posing)return studio.cue
            if(garland.performing)return "六件挂饰，六位朋友的屋顶音乐会"
            if(p.time-noticedAt<4.2 && note.isNotEmpty())return note
            if(selected>=0 && !studio.invited)return "读过 "+studio.opened.countOneBits()+" / 8　碰檐灯请鸟儿带路"
            if(p.time-partyAt<5.8)return "嘘，屋顶上开舞会了！"
            if(studio.invited&&!studio.printed)return "点桌上的照相机，叫邮差一起拍！"
            if(studio.printed && (p.time/5.5).toInt()%4==0)return "再拆一次，看看大家拍完照写了什么"
            return when((p.time/5.5).toInt()%4){
                0->"打开八个信格，请邮差也来合影"
                1->"碰屋檐的灯，请知更鸟带路"
                2->when(garland.count){
                    6->"碰红袜子，听屋顶音乐会"
                    0->"敲对左右，朋友会送你小礼物"
                    else->"挂好 "+garland.count+" / 6　点空星星，听下一封"
                }
                else->if(garland.count==0)"点羽毛笔，听刚才的几声" else "双击收到的信，重听小节"
            }
        }
        return when(step){
            Step.QUIET->"身后邮局，信封会唱歌"
            Step.CALL->if(cursor==0)"$sender 寄来一首歌" else if(BellSong.side(call.key(cursor-1))==0)"听，左边响了" else "听，右边响了"
            Step.YOURS->{
                val side=if(focusSide==0)"左" else "右"
                when{
                    focusSide>=0&&back->"试试"+side+"边的信封，随你弹"
                    focusSide>=0->"试试"+side+"铃，也能自己编"
                    else->(if(back)"点两边的信封 " else "敲左右铃回信 ")+answer.length+" / "+call.tune.length
                }
            }
            Step.DUET->if(garland.awarded)garland.result else "听，"+sender+"在回你的歌"
            Step.SENT->when{
                garland.awarded&&age<2.55->garland.result+"　"+garland.count+" / 6"
                garland.awarded&&garland.count==6&&age<5.72->"回信桌，碰红袜子听音乐会"
                garland.awarded&&age<5.72->if(garland.precise)response else "跟着停顿敲，挂饰会亮星"
                age<3.2->response
                back&&!replaying&&!garland.precise->"点羽毛笔再敲，点信徽换一封"
                back->"点信徽拆下一封"
                else->"点音乐信拆下一封，碰鼻子退出"
            }
        }
    }
    fun onConcert(){
        garland.quiet()
        musicBox="";note="";partyAt=-1000.0;hush();studio.clear();repriseIndex=if(previous!=null)0 else -1
        repriseScale=previous?.pickupScale()?:1.0
        lifted.fill(-1000.0)
        due=.176
    }
    private fun carry(){
        val song=previous?:return
        // A soft, harmonically safe ornament in the first bar. Never write
        // over a player's independent four-note signature in the finale.
        if(repriseIndex !in song.tune.indices || p.songTime<due || !p.inConcert)return
        val i=repriseIndex++
        val key=song.key(i)
        val pitch=soundMap[key]
        val side=BellSong.side(key)
        lifted[side]=p.time
        p.sound("railkey$key",p.ride.hand(side),.468,2.0.pow(pitch/12.0))
        pressed[key]=p.time
        due+=song.gap(i)*repriseScale
    }
    fun tick(){
        val now=p.time
        garland.tick()
        if(p.inConcert){carry();return}
        if(step==Step.QUIET){
            studio.tick()
            if(musicBox.isNotEmpty()&&now>=unroll){
                ring(musicBox[repeatIndex]-'0',.64)
                repeatIndex++;unroll+=.315
                if(repeatIndex>=musicBox.length)musicBox=""
            }
            return
        }
        if(now<due)return
        when(step){
            Step.CALL->{
                if(cursor==call.tune.length){phase(Step.YOURS);return}
                val k=call.key(cursor)
                ring(k,.67)
                due+=call.gap(cursor);cursor++
            }
            Step.DUET->{
                if(cursor==score.tune.length){
                    p.sound(if(matched)"together" else "starwake",if(front)Post.home else emblem*Town.WORLD,.41,1.0)
                    phase(Step.SENT)
                    return
                }
                val key=score.key(cursor)
                val bass=root[voice]
                if(cursor==0||cursor==score.tune.lastIndex){
                    p.sound("strings",if(front)Post.home else pen*Town.WORLD,.32,2.0.pow((if(cursor==0)bass else 0)/12.0))
                }
                ring(key,.63,voice)
                due+=score.gap(cursor);cursor++
            }
            else->Unit
        }
    }
    fun paint()=illustration.paint()
}
