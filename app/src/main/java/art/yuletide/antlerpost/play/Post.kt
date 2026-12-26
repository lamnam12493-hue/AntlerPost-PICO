package art.yuletide.antlerpost.play

import kotlin.math.*
import art.yuletide.antlerpost.play.Town.COUNT
import art.yuletide.antlerpost.play.Town.mouths
import art.yuletide.antlerpost.play.Town.homes

enum class Phase { READY, PULL, ASSIST, FLY, LAND, THANKS, GIFT, OPEN, TREE }
class Post(val sound:(String,V,Double,Double)->Unit={_,_,_,_->}){
    companion object {
        // Move the board, its collision surfaces and its moving parts together.
        const val BOARD=.818
        const val HAND=.773*BOARD
        private val route=intArrayOf(2,1,3,5,7,4,0,6)
        val home=V(0.0,-.166,-.474)
        val deer=V(0.0,-.313,-.608)*BOARD
        val received=V(0.0,-.147,-.451)
    }
    val toys=mutableListOf<Toy>()
    internal fun item(name:String,mesh:String=name,parent:String="")=
        Toy(name,mesh,parent).also{toys.add(it)}
    private val scenery=Scenery.fixed.map{item(it)}
    private val houses=List(COUNT){item("house"+it)}
    private val evening=Evening(this,scenery.first{it.id=="envSky"})
    private val light=List(COUNT){item("window"+it,"windows"+it,"house"+it)}
    private val cards=List(COUNT){item("replyNote$it")}
    private val seals=List(COUNT){item("postSeal$it","auraOrb0","replyNote$it")}
    private val mug=item("cocoa","auraSteam")
    private val mailSlots=List(COUNT){V((1.5-it%4)*.20991,if(it<4).096 else -.091,.902)*.642+V(.0,.0117,.0)}
    private val arrivals=doubleArrayOf(1.73,4.43,7.152)
    private val friends=List(COUNT){item("friend"+it,parent="house"+it)}
    private val gifts=List(COUNT){item("token"+it)}
    private val halos=List(COUNT){item("halo"+it,"rim","house"+it)}
    private val waiting=List(COUNT){item("waiting"+it,"focus","house"+it)}
    private val garlands=List(COUNT){item("garland"+it,"garland","house"+it)}
    private val baton=List(13){item("baton"+it,if(it==0)"spark" else "bead")}
    private val little=item("deer")
    private val collar=item("collar",parent="deer")
    private val sled=item("sled")
    private val twinkles=List(8){item("twinkle"+it,"spark")}
    private val acting=DeerAct(this)
    private val hair=item("happy",parent="deer")
    private val cap=item("postcap",parent="deer")
    private val paws=List(2){item("paw$it","paw","sled")}
    private val bells=List(2){item("charm$it","charm","deer")}
    private val neckBell=item("breast",parent="deer")
    private val tails=item("scarf",parent="deer")
    private val nose=item("nose",parent="deer")
    private val arms=listOf(item("hornL",parent="deer"),item("hornR",parent="deer"))
    private val ears=listOf(item("earL",parent="deer"),item("earR",parent="deer"))
    private val bands=listOf(item("bandL","band"),item("bandR","band"))
    private val pack=item("parcel")
    private val snap=item("railImpulse","auraLaunch")
    private val dart=item("ribbonFlight","auraSlip","parcel")
    private val lid=item("parcelLid",parent="parcel").apply {p=V(0.0,.0301,0.0)}
    private val bonus=item("reply")
    private val top=item("replyLid",parent="reply")
    private val pine=item("tree",parent="reply")
    private val topper=item("topper",parent="tree")
    private val tags=List(COUNT){item("tag"+it,parent="tree")}
    private val bellFall=List(5){item("fallenBell"+it,"jingler")}
    private val runner=item("runner")
    private val ice=IceDance(this)
    private val skateMarks=List(8){item("blade$it",if(it%2==0)"auraOrb3" else "glintMint")}
    private val floats=List(6){item("tracer"+it,"spark")}
    private val waltz=List(COUNT){item("chorus"+it,"light"+it)}
    private var skyFrom=Z
    private var lastLockTone = -2.0
    private val homecoming=Homecoming(this)
    private val catchlight=item("catchlight","mark")
    private val guide=List(17){item("trail"+it,"bead")}
    private val burst=List(21){item("confetti"+it,if(it%3==0)"puff" else "spark")}
    private val snowman=item("postman")
    private val flakes=List(4){item("snowfall"+it,"snow")}
    private val locator=item("locator","mark")
    private val rim=item("fingerBow","mark")
    private val contactSpark=List(6){item("fingerKnot$it",if(it%2==0)"glintAmber" else "spark")}
    private val lockHalo=item("chimneyCrown","mark")
    private val lockStar=item("chimneyStar","glintAmber")
    private var lockTime=-3.0
    var nearParcel=false
        internal set
    var trackingAllowed=true
    var handAvailable=false
        internal set
    var lostAt=-5.0
        internal set
    var blockedAt=-5.0
        internal set
    val nearPause get()=time-lostAt<1.35
    private val wave=item("wave","mark")
    private val spruce=item("spruce")
    private val firGlow=item("glareFir")
    private val iceMarker=item("rink","auraOrb3")
    private val pile=item("driftPile")
    private val gooseneck=item("fingerBridge").apply {size=scale(BOARD)}
    val ride=SnowRoute(this)
    val rail=ChimeRail(this)
    internal val signature=Signature(this)
    val skyScore=MusicSky(this)
    internal val lighting=LightScore(this)
    val choir=StarChoir(this)
    private val railway=RailService(this)
    private val residents=Neighbours(this,railway)
    internal val starGuide=StoryStar(this)
    internal val mail=SnowMail(this)
    internal val keepsakes=SleighKeepsakes(this,sled)
    private val guests=GuestBand(this)
    private val chimes=Chimes(this)
    private val charms=Enchantment(this)
    private val windows=ShowWindows(this)
    private val parade=Parade(this)
    private val skate=item("skate")
    private val dust=List(9){item("drift"+it,"clump")}
    private val comet=item("comet")
    private val star=item("solstice","focus")
    private val sparks=List(3){item("bloom"+it)}
    var phase=Phase.READY;private set
    var time=0.0;private set
    var age=0.0;private set
    val order=mutableListOf<Int>()
    val lit=BooleanArray(COUNT)
    private val bounce=DoubleArray(COUNT){-8.0}
    private val fired=DoubleArray(COUNT){-8.0}
    private val shine=DoubleArray(COUNT){-8.0}
    private val bonusTimes=DoubleArray(Town.EXTRA_COUNT){-32.0}
    val discovered=BooleanArray(Town.EXTRA_COUNT)
    fun after(key:Int)=time-bonusTimes[Town.extra(key)]
    private var draw=Z
    private var reach=Z
    private var stretch=Z
    private var ghost=Z
    private var tracking=false
    private var aim=0.0
    private var effort=0.0
    private var start=home
    private var end=Z
    private var power=0.0
    private var speed=.85
    private var picked=-1
    private var treeAt:V?=null
    private var treePick:V?=null
    private var unwrap=Z
    var held="";private set
    val returnBase get()=bonus.p
    val lastNote get()=time-shine.maxOrNull()!!
    private var cheer=-10.0
    private var recoil=-10.0
    private var fling=-10.0
    private var melody=-1
    private var replay=-40.0
    private var frost=-10.0
    private var drift=Z
    private var lastLock=-1
    private var lastBell=-1.0
    private var lastStep=0
    private var lastPhrase=-8.0
    private var roofIndex=-1
    var target=-1;private set
    var lastHit=-1;private set
    var singer=-1;private set
    var measure=-1;private set
    var misses=0;private set
    var sent=0;private set
    var repeated=false;private set
    val strength get()=effort
    val songTime get()=time-replay
    val inConcert get()=phase==Phase.TREE && songTime<Town.END+1.37
    val parcelPosition get()=if(phase==Phase.GIFT||phase==Phase.OPEN||phase==Phase.TREE) bonus.p else pack.p
    val nosePosition get()=little.p+little.rot*nose.p*HAND
    val focus get()=if(phase==Phase.TREE)bonus.p+V(0.0,.107,0.0) else parcelPosition
    // Only actual visits count. Mailboxes, location hints and repeated taps do not.
    var pals=0; private set
    val palCount get()=pals.countOneBits()
    val bestFriends get()=pals==Town.FRIENDS
    val hasPicture get()=pals and Town.EARLY_PICTURE==Town.EARLY_PICTURE
    val lookingFor get()=Town.animalIndex(seeking)
    var seeking=-1; private set
    var newPal=-1; private set
    private var metAt=-60.0
    val sincePal get()=time-metAt
    var bookmark=""; private set
    private val guideStar=item("pawStar","focus")
    private val beacon=item("pawGlow","auraOrb0")
    val canResume get()=bookmark.isNotEmpty()&&order.isEmpty()&&phase==Phase.READY&&atRest
    fun restoreBook(friends:Int,save:String){
        pals=if(friends in 0..Town.FRIENDS)friends else 0
        bookmark=""
        if(save.length!=10 || save[8]!=':' || save.take(8).toSet()!=('0'..'7').toSet())return
        val theme=Finale.entries.firstOrNull{it.bit==save.last()-'0'} ?: return
        if((theme.bit and stamps)==0)return
        if(stamps!=Finale.ALL && theme!=Finale.forHouse(save[7]-'0'))return
        previous=theme;bookmark=save
    }
    fun findFriend(index:Int):Boolean{
        if(!atRest||index !in Town.animalTargets.indices)return false
        residents.chosenBird=0
        seeking=Town.animalTargets[index]
        val p=intercept(seeking,time)
        cue("glass",p,.38,1.19)
        return true
    }
    fun stopFinding(){seeking=-1}
    var stamps=0; private set
    var finale=Finale.HEARTH; private set
    private var previous:Finale?=null
    var shortRound=false; private set
    private var sealed=false
    val stampCount get()=stamps.countOneBits()
    fun restoreStamps(bits:Int){ stamps=bits and Finale.ALL }
    val reserved get()=starGuide.house.takeIf{it>=0} ?: Finale.reserve(order,stamps,previous)
    val assistTarget:Int get(){
        val last=reserved
        // Change the very first sound even for players who only tap the parcel.
        if(order.isEmpty() && previous!=null){
            val lead=when(previous){Finale.AURORA->1; Finale.TRAIN->7; else->5}
            if(lead!=last)return lead
        }
        return route.firstOrNull{!lit[it]&&it!=last} ?: if(last>=0)last else 2
    }
    internal fun reprise():Boolean {
        val plan=starGuide.kind
        val keep=when{
            phase==Phase.TREE && atRest && order.size==COUNT && sealed -> Finale.retained(order)
            canResume -> Finale.retained(bookmark.take(8).map{it-'0'})
            else -> return false
        }
        reset()
        starGuide.keep(plan)
        shortRound=true
        for(i in keep){
            fired[i]=time-2.5
            lit[i]=true;rail.wake(i,order.size);order.add(i)
        }
        railway.dispatch()
        cue("pluck",home,.6,1.17)
        drawScene()
        return true
    }
    internal fun encore():Boolean {
        if(phase!=Phase.TREE || !atRest || order.size!=COUNT || stamps!=Finale.ALL || !sealed)return false
        playAgain(finale.next())
        return true
    }
    internal fun hearStamp(kind:Int):Boolean {
        val ending=Finale.entries.getOrNull(kind) ?: return false
        if(!atRest || phase!=Phase.TREE || !sealed || stamps!=Finale.ALL)return false
        playAgain(ending);return true
    }
    private fun cue(s:String,p:V=home,volume:Double=.75,pitch:Double=1.0)=sound(s,p,volume,pitch)
    private fun go(next:Phase){phase=next;age=0.0}
    init { acting.reload(true);drawScene() }
    fun reset(){
        cue("stop")
        mail.clear();starGuide.clear()
        sealed=false;shortRound=false;finale=Finale.HEARTH
        seeking=-1;newPal=-1;metAt=-60.0
        treeAt=null;treePick=null;unwrap=Z;held="";lastHit=-1;singer=-1;measure=-1;lastPhrase=-8.0
        order.clear();lit.fill(false);fired.fill(-8.0);bounce.fill(-8.0);shine.fill(-8.0)
        bonusTimes.fill(-32.0);discovered.fill(false);roofIndex=-1;repeated=false
        frost=-10.0;cheer=-10.0;recoil=-10.0;fling=-10.0;replay=-40.0;lastBell=-1.0
        melody=-1;ride.reset();rail.reset();signature.clear();skyScore.reset();lighting.reset();choir.reset();railway.reset();charms.clear();lastLockTone=-2.0
        nearParcel=false;lostAt=-5.0;blockedAt=-5.0;effort=0.0;draw=Z;reach=Z;target=-1;picked=-1;misses=0;sent=0
        lastStep=0;lastLock=-1;acting.reload(true);go(Phase.READY);drawScene()
    }
    fun tap(key:String="parcel",alreadyGripped:Boolean=false){
        if(key=="reset"){reset();return}
        if(mail.input(key))return
        if(key=="letterStar"){
            if(starGuide.last&&starGuide.house>=0&&atRest&&phase==Phase.READY)tap("house"+starGuide.house)
            return
        }
        val gem=rail.key(key)
        if(gem>=0){rail.pluck(gem);return}
        if(key=="sled0"||key=="sled1"){ride.shift(if(key=="sled0")-1 else 1);return}
        val reindeerBell=ride.key(key)
        if(reindeerBell>=0){ride.strike(reindeerBell);return}
        if(held.isNotEmpty())return
        if(key=="nose"){
            if(phase==Phase.TREE){reset();cue("pluck");return}
            if(phase==Phase.READY && acting.tickleNose())cue("boop",nosePosition)
            return
        }
        val letter=key.startsWith("replyNote")
        val bird=when(key){"robin"->0;"robin1"->1;"robin2"->2;else->-1}
        if(bird>=0 && atRest)residents.chosenBird=bird
        val i=when(key){
            "spruce"->Town.TREE;"clock"->Town.CLOCK;"train"->Town.TRAIN;"rink"->Town.RINK
            "postie"->Town.MAIL;"hare"->Town.HARE;"fox"->Town.FOX
            "fawn"->Town.STAG;"cubby"->Town.CUB;"robin","robin1","robin2"->Town.BIRD
            "snow"->Town.SNOW;"comet"->Town.SKY
            else->if(key.startsWith("house"))key.drop(5).toIntOrNull()?:-1
                else if(letter)key.drop(9).toIntOrNull()?:-1 else -1
        }
        if(letter&&(i !in 0 until COUNT||!lit[i]))return
        val source=if(letter)mailSlots[i] else null
        when(phase) {
            Phase.READY->{
                if(i in 0 until COUNT&&lit[i]){
                    if(canRepeat()){repeated=true;lastHit=i;perform(i,order.indexOf(i),false,source)}
                    return
                }
                if(!Town.valid(i)&&key!="parcel")return
                picked=if(Town.valid(i))i else assistTarget
                acting.grasp();ride.ready();target=picked;draw=Z;reach=Z;stretch=Z;tracking=false;if(!alreadyGripped)cue("pluck");go(Phase.ASSIST)
            }
            Phase.GIFT->if(key=="reply"||key=="replyLid"||key=="parcel")open()
            Phase.TREE->when{
                inConcert->if(i in 0 until COUNT){bounce[i]=time}
                i in 0 until COUNT && canRepeat()->{repeated=true;lastHit=i;perform(i,order.indexOf(i),false,source)}
                key=="tree"||key=="reply"||key=="parcel"||key=="topper"->playAgain()
                i>=COUNT && Town.valid(i) ->{ end=intercept(i,time);lastHit=i;fling=time;surprise(i) }
            }
            else->Unit
        }
    }
    fun grab(key:String):Boolean {
        if(held.isNotEmpty()||mail.active)return false
        when {
            key=="parcel" && phase==Phase.READY->if(!begin())return false
            (key=="reply"||key=="replyLid") && phase==Phase.GIFT->{
                unwrap=Z;cue("tight",bonus.p,.45,1.19)
            }
            (key=="tree"||key=="reply"||key=="topper") && phase==Phase.TREE ->{
                treePick=bonus.p;cue("pluck",bonus.p,.42,1.13)
            }
            else->return false
        }
        held=key;return true
    }
    fun move(delta:V){
        if(held.isEmpty()|| !delta.sane())return
        when(phase){
            Phase.PULL->pull(delta)
            Phase.GIFT->{
                val amount=min(1.0,.081/max(.0001,delta.length()))
                unwrap=delta*amount
            }
            Phase.TREE->{
                val p=(treePick?:return)+delta
                val z=p.z.coerceIn(-1.055,-.388)
                treeAt=V(p.x.coerceIn(-.74,.74),p.y.coerceIn(-.56,.31),z)
            }
            else->Unit
        }
    }
    fun letGo(cancel:Boolean=false){
        if(held.isEmpty())return
        held=""
        when(phase){
            Phase.PULL->release(cancel)
            Phase.GIFT->{ if(!cancel && unwrap.length()>.013)open() else unwrap=Z }
            Phase.TREE->{
                if(cancel)treeAt=treePick
                treePick=null
                if(!cancel)cue("lock",bonus.p,.58,1.18)
            }
            else->Unit
        }
    }
    fun begin():Boolean{
        if(phase!=Phase.READY||mail.active)return false
        residents.chosenBird=0
        acting.grasp();ride.ready();go(Phase.PULL);draw=Z;reach=Z;stretch=Z;tracking=false;aim=0.0;effort=0.0;target=-1;lastLock=-1;lastStep=0
        starGuide.aim(-1)
        cue("pluck",home,.86,1.07);return true
    }
    /** Pull back to reach the raised row, sideways to change column. */
    fun pull(delta:V){
        if(phase!=Phase.PULL|| !delta.sane())return
        draw=V(delta.x.coerceIn(-.147,.147),delta.y.coerceIn(-.245,.082),delta.z.coerceIn(-.03,.232))
        aim=-draw.x/Town.STEP
        effort=charge(draw)
        target=if(effort<Town.SHORT)-1 else Town.choose(ride.lane(aim,effort),effort,target)
        stretch=pocket(draw)
        val step=(effort/.040).toInt().coerceIn(0,5)
        if(step>lastStep && time-lastBell>.088){cue("tight",home+reach,.38,1+step*.087);lastBell=time}
        lastStep=step
        if(lastLock!=target){starGuide.aim(target);lockTime=time}
        if(lastLock!=target && target in 0 until COUNT&&time-lastLockTone>.104){
            lastLockTone=time;cue("lock",mouths[target],.31,.78+target*.059)
        }
        lastLock=target
    }
    private fun charge(d:V):Double {
        // A seated hand traces an arc. Count the dominant direction once,
        // retaining a little of the other axis for long deliberate pulls.
        val down=max(.0,-d.y)
        val back=max(.0,d.z)*.87
        return max(.225*abs(d.x),max(down,back)+.14*min(down,back))
    }
    private fun pocket(d:V):V{
        // A supple band follows the first centimetres, then resists increasingly.
        val back=max(.0,-d.y)+max(.0,d.z)*.764
        return V(1.137*d.x/(1+1.41*abs(d.x)),min(.023,d.y)*.721/(1+3.22*back),
            min(.093,max(.0,d.z)*.66+max(.0,-d.y)*.369))
    }
    fun release(cancel:Boolean=false) {
        if(phase!=Phase.PULL)return
        if(cancel||effort<Town.SHORT||target<0){
            acting.relax(reach);go(Phase.READY);effort=0.0;target=-1;reach=Z;draw=Z
            if(!cancel)cue("boop",home,.31,1.26)
            return
        }
        launch()
    }
    private fun assisted() {
        val k=smooth(age/.317)
        draw=ride.pull(picked)*k;reach=pocket(draw)
        aim=-draw.x/Town.STEP;effort=charge(draw)
        if(age>=.38)launch()
    }
    private fun skater(t:Double)=ice.point(t)
    private fun intercept(i:Int,t:Double):V=when(i){
        Town.RINK->skater(t)+V(.0,.104,.0)
        Town.TRAIN->railway.destination(t)
        in Town.MAIL..Town.BIRD->residents.destination(i,t)
        else->Town.spot(i,ride.lane(aim,effort),effort)
    }
    private fun travel()=.747+min(.304,effort*1.81)
    private fun destination()=intercept(target,time+travel())
    private fun launch(){
        if(phase==Phase.PULL)reach=reach.mix(stretch,.688)
        start=home+reach;end=destination();power=effort;speed=travel()
        // A firm, close attack. Stretch changes its weight more than pitch.
        // The air passes toward the actual target, not the hand pulling back.
        val force=(power/.169).unit()
        val side=(end.x-ride.origin.x).coerceIn(-.868,.868)
        cue("send",start,.666+.174*force,1.065-.139*force+.009*(sent%3))
        cue("swoosh",V(side*.347,.011,-.677),.431+.287*force,.911/speed)
        sent++;recoil=time;ride.launched();go(Phase.FLY)
    }
    private fun arc(a:V,b:V,u:Double,lift:Double)=a.mix(b,u)+V(0.0,4.0*lift*u*(1-u),0.0)
    // Set the apex high enough to descend through even a raised chimney.
    private fun flight(t:Double,from:V,to:V,p:Double):V {
        val f=t.unit()
        val u=f*(1+.112*(1-f))
        // Send the box forward first, clearing the antlers and keeping the whole arc in view.
        val lift=.134+.255*max(.0,to.y-from.y)+min(.049,p*.292)
        val relative=to-ride.origin
        return arc(from,relative,u,lift)+V(.0,.0,(relative.z-from.z)*.55*u*(1-u))
    }
    internal fun canRepeat() = time-lastPhrase >= (if(measure==0)4 else 3)*Town.TICK-.012
    private fun arrival(){
        go(Phase.LAND);fling=time;cheer=time;lastHit=target;repeated=false;ride.landed(end)
        if(target !in 0 until COUNT){
            misses++;surprise(target);return
        }
        repeated=lit[target]
        if(!repeated){
            order.add(target);lit[target]=true;fired[target]=time
            if(order.size==2) railway.dispatch()
        }
        cue("pocket",end,if(repeated).342 else .447,1.04-.013*target)
        perform(target,order.indexOf(target),false)
    }
    private fun surprise(a:Int) {
        if(a<COUNT)return
        val id=Town.extra(a)
        if(a==Town.MAIL)mail.studio.invite()
        val index=Town.animalIndex(a)
        if(index>=0){
            if(a==seeking)seeking=-1
            val bit=1 shl index
            if(pals and bit==0){
                pals=pals or bit;newPal=index;metAt=time
                cue(if(bestFriends)"starwake" else "glass",end,if(bestFriends).68 else .36,1.0+.049*index)
            }
        }
        charms.play(a,end)
        bonusTimes[id]=time;discovered[id]=true
        when(a) {
            Town.TREE->{cue("branches",end,.91);cue("poof",end,.54)}
            Town.CLOCK->cue("cuckoo",end,.84)
            Town.SNOW->{frost=time;drift=end;cue("poof",end,.89)}
            Town.RINK->cue("skateseq",end,.94)
            Town.TRAIN->{railway.greet();cue("train",end,.87)}
            Town.MAIL->{cue("salute",end,.84);cue("flutter",end,.48)}
            Town.HARE->cue("bunny",end,.85)
            Town.FOX->cue("vixen",end,.87)
            Town.STAG->cue("forest",end,.89)
            Town.CUB->cue("lantern",end,.88)
            Town.BIRD->cue("robin",end,.91)
            Town.SKY->{skyFrom=end;cue("startrail",end,.96)}
            else->{roofIndex=(a-Town.EAVES).coerceIn(0,COUNT-1);cue("roof",end,.82);cue("poof",end,.54)}
        }
    }
    private fun perform(i:Int,j:Int,concert:Boolean,source:V?=null) {
        bounce[i]=time;shine[i]=time;singer=i;measure=j;lastPhrase=if(concert)replay+Town.cueAt(j) else time
        skyScore.enter(i,j,concert,source)
        if(!concert){
            cue("voice"+i+"bar"+j,source?:mouths[i],.95)
            cue("band"+j,V(0.0,.237,-1.68),.042+.067*j)
            // Previously visited homes play their own quiet responses to this phrase.
            for(k in 0 until j) {
                val neighbor=order[k]
                cue("echo"+neighbor+"bar"+j,mouths[neighbor],.392)
            }
        }
    }
    private fun open(){
        held="";go(Phase.OPEN);cue("open",received,.67);fling=time;end=received+V(0.0,.054,0.0)
        cheer=time
    }
    private fun playAgain(theme:Finale=Finale.forHouse(order.last())){
        if(order.size!=COUNT)return
        seeking=-1;melody=0;replay=time;finale=theme;sealed=false
        mail.onConcert()
        // The audio thread runs the complete timed score. Animation follows this same clock.
        val variant=if(theme==Finale.forHouse(order.last())) "" else "@"+theme.bit
        cue("concert"+order.joinToString("")+variant+signature.score(),received,1.0);music()
    }
    private fun music(){
        if(melody<0)return
        while(melody<COUNT&&songTime>=Town.cueAt(melody)){
            val at=melody++
            perform(order[at],at,true)
        }
        if(melody==COUNT&&songTime>=Town.END+.68){
            // Tapping the gift or skipping the concert does not earn a stamp.
            sealed=true; stamps=stamps or finale.bit; previous=finale
            if(starGuide.kind==finale.ordinal)starGuide.clear()
            bookmark=order.joinToString("")+":"+finale.bit
            melody=-1
        }
    }
    fun update(seconds:Double){
        if(!seconds.isFinite()||seconds<0)return
        var left=min(seconds,1.0)
        while(left>1e-7){
            val dt=min(left,.025);time+=dt;age+=dt;left-=dt
            ride.tick(dt)
            acting.followGift(dt,unwrap,treeAt)
            if(acting.littlePuff(dt))cue("poof",nosePosition,.37,1.29)
            mail.tick()
            choir.tick()
            railway.tick()
            if((phase==Phase.PULL||phase==Phase.ASSIST)&&target>=0){
                val point=destination()
                ghost=if(!tracking)point else ghost.mix(point,1-exp(-33.0*dt))
                tracking=true
            }else tracking=false
            when(phase){
                Phase.PULL -> {
                    reach=reach.mix(stretch,1-exp(-36.0*dt))
                    acting.track(reach,effort,dt)
                    if(age>22){held="";release(true)}
                }
                Phase.ASSIST -> {assisted();acting.track(reach,effort,dt)}
                Phase.FLY -> {
                    val apex=speed*.258
                    if(age-dt<apex&&age>=apex){
                        // A two-octave sparkle, tuned to the recipients. Bell
                        // tricks already supply their own foreground sound.
                        val rate=when(target){
                            0,5,Town.TREE->.749154
                            1,7,Town.HARE->1.122462
                            3,6,Town.SKY->1.33484
                            4,Town.CLOCK->.890899
                            else->1.0
                        }
                        cue("starwake",end,if(ride.accent==0).418 else .132,rate)
                    }
                    if(age>=speed)arrival()
                }
                Phase.LAND -> {
                    if(target==Town.SNOW&&age>=.276&&age-dt<.276)cue("boop",drift,.7,.84)
                    if(order.size==COUNT&&age>=1.41){
                        go(Phase.THANKS);cue("reply",mouths[6],.72);cue("midnight",Town.clock,.54);target=-1
                    } else if(order.size!=COUNT&&age>=if(order.size==1&&target in 0 until COUNT).996 else .698){
                        reach=Z;draw=Z;effort=0.0;target=-1;acting.reload();go(Phase.READY)
                    }
                }
                Phase.THANKS -> {
                    if(age-dt<.931&&age>=.931)cue("glass",Homecoming.high,.384,1.331)
                    if(age-dt<Homecoming.TOUCH&&age>=Homecoming.TOUCH)cue("pluck",received,.623,1.116)
                    if(age>=Homecoming.WAIT)go(Phase.GIFT)
                }
                Phase.OPEN -> {
                    if(age-dt<.511&&age>=.511)cue("glass",received+V(.0,.184,.0),.299,1.496)
                    if(age>=Homecoming.SONG){go(Phase.TREE);playAgain()}
                }
                Phase.TREE->music()
                else->Unit
            }
        }
        drawScene()
    }
    private fun drawScene(){
        val pulling=phase==Phase.PULL||phase==Phase.ASSIST
        val turning=if(pulling) aim*.651 else if(phase==Phase.FLY) aim*.65*(1-smooth(age/speed)) else if(inConcert)sin(PI*songTime/Town.TICK)*.45 else .0
        val k=if(pulling) (effort/.161).unit() else 0.0
        val rest=phase==Phase.READY
        val t=time
        val bounceBack=sin(29*(t-recoil))*exp(-7*(t-recoil))
        val aimPoint=if(tracking)ghost else destination()
        val watching=if(pulling)aimPoint else end
        val direction=(watching.x-ride.origin.x)/max(.65,ride.origin.z-watching.z)
        val ray=(direction*1.23).coerceIn(-1.0,1.0)
        val kick=t-recoil
        val noseTap=acting.tickle
        val nod=pulse(t-recoil,.43)
        val micro=sin(t*2.31)
        val flying=phase==Phase.FLY
        val fn=(age/speed).unit()
        val relax=if(flying)1-smooth(age/.096) else 0.0
        val carry=when {
            pulling->home+reach
            flying->flight(fn,start,end,power)
            else->home+V(0.0,.003*micro,0.0)+(if(rest)acting.atRest else Z)
        }
        val wonder=if(flying)pulse(fn,1.0)else .0
        acting.watch(turning,ray,wonder,kick)
        val jiggle=when{
            phase==Phase.LAND->acting.bounce
            inConcert->.43*pulse(songTime%Town.TICK,Town.TICK)
            else->pulse(t-cheer,.64)
        }
        val sense=if(flying)direction.coerceIn(-.81,.81) else .0
        val stretchY=if(pulling)(-reach.y*.438) else if(flying)-reach.y*.438*relax else acting.relaxation
        val gaze=(if(rest).098*sin(t*1.037) else .0)+.049*turning+acting.headTurn-.53*acting.bend
        val weight=(if(rest)acting.seatDip else .0)+acting.contact
        val duck=if(pulling)k else if(flying)(power/.161).unit()*relax else 0.0
        val lean=acting.bend+.0062*duck*tanh(aim*2.98)
        val deerPos=deer+V(lean+.006*turning+.021*sense*wonder,.0041*micro-stretchY+.013*jiggle-.014*nod-.0102*weight+.0052*acting.curious+acting.rise,.006*noseTap-.014*wonder)
        little.pose(deerPos,spin(-.344-.071*nod-.093*jiggle+.097*duck+.113*weight-.105*acting.curious+acting.chin,
            gaze, .043*sin(t*1.1)+.184*noseTap+.053*turning-.091*jiggle-.89*acting.bend+.093*weight+acting.headTilt),HAND)
        sled.pose(V(.347*acting.bend,-.3779*BOARD+.005*micro+.008*jiggle-.004*weight,-.613*BOARD),spin(-.109,.019*sin(t*1.19),.009*sin(t*1.47)),HAND)
        val salute=(phase==Phase.THANKS||phase==Phase.GIFT||phase==Phase.OPEN||phase==Phase.TREE)
        for(i in twinkles.indices){
            val a=i*2.399+t*.48
            val side=if(i%2==0)-1.0 else 1.0
            val r=1.08+.062*cos(a)
            val lev=.094+.144*sin(a*.44)+i*.037
            twinkles[i].pose(V(side*r,lev,-1.71+.127*sin(a)),spin(z=.56*t+i),(.25+.75*abs(sin(a*2.1)))*if(salute)1.88 else 1.036)
        }
        val brim=pulse(kick-.054,.361)-.348*pulse(kick-.415,.241)
        val lift=pulse(acting.receiving-.183,.438)
        acting.pose(k,jiggle,brim)
        hair.shown=acting.smiling
        cap.pose(V(-.044,.0562+.0026*micro+.0076*jiggle+.0136*brim+.0097*lift-.0032*weight+.0074*acting.hat,.0244),
            spin(.043+.314*brim-.081*duck,-.121+.091*lift,.038+.24*brim-.087*noseTap+.118*weight+.198*acting.hat),1.071)
        tails.pose(V(.04,-.065,.036),spin(.186+.213*nod+.221*duck,.363,.467+.13*sin(t*4.172)+.804*brim+.329*lift))
        neckBell.pose(V(.0,-.082,.062),spin(.15*bounceBack,.241*sin(t*2.53),.173*sin(t*3.512)+.68*jiggle+.413*brim-.341*weight))
        for(i in 0..1){
            val side=i*2-1
            val wave=max(acting.wave(i),if(rest&&sent==0&&i==0&&noseTap<=.01&&!mail.active&&acting.muzzle<.002)pulse(t%7.741-1.811,1.267) else .0)
            val catching=max(.0,acting.contact)+.74*lift
            val paw=.007*k+.008*brim+.024*(catching+jiggle)
            paws[i].pose(V(side*(.071+.008*wave-.009*catching-.006*duck)+.284*acting.bend,.016+.003*sin(t*2.938+i)+.043*wave+paw,.05),
                spin(.248+wave*.827+.416*duck+.38*catching,.126*side,side*(.052+.217*k+.231*catching+wave*.419*cos(t*16.394))),.956)
        }
        nose.pose(V(0.0,-.0138+.0011*k,.0734),identity,1.0+.195*noseTap+.083*jiggle+.055*duck+.042*weight+acting.muzzle)
        val middle=when {
            pulling || rest -> carry+V(0.0,-.005,-.012)
            flying -> (home+reach*relax)+V(0.0,-.005,-.012-.016*bounceBack)
            else -> home+V(0.0,-.005+micro*.003,-.012)
        }
        for(i in 0..1) {
            val s=i*2-1
            val pivot=V(.0434*s,.0528,-.0133)
            val flex=spin(x=duck*.154+.107*bounceBack-.066*weight,z=s*(.127*duck+.089*bounceBack-.062*weight))
            arms[i].pose(pivot,flex)
            bells[i].pose(pivot+flex*V(.115*s,.084,.003),spin(-.163,.0,.239*s+.26*sin(t*3.39+i)+.657*bounceBack*s-.343*weight*s+.221*k*s))
            ears[i].pose(V(.0628*s,.0251,-.01),
                spin(x=.23*duck-.188*brim,y=s*.211*duck,
                    z=s*(.044*sin(t*2.66+i)+acting.ear(i)+.148*jiggle+.089*turning*s-.318*duck-.238*weight+.122*acting.curious)))
            val tip=little.p+little.rot*(pivot+flex*V(.0884*s,.0816,.0086))*HAND
            val away=middle-tip
            bands[i].pose3(tip+away*.5,alongX(away),V(max(.001,away.length()),HAND*(1.0-k*.14),HAND))
        }
        val rp=if(rest)acting.seatScale else 1.0
        val vanish=if(flying)1-smooth((fn-.80)/.225) else 1.0
        val giftRot=if(flying)spin(-.21+.26*fn, .13+2*PI*fn,.24*sin(2*PI*fn))
            else spin(-.095+.041*sin(t*2.47),.217+.085*sin(t*1.7),-.103*turning-.035*sin(t*2.28)-.144*weight)
        val grasp=phase==Phase.PULL
        val pinch=if(grasp)pulse(age,.174) else .0
        val armed=grasp || (phase==Phase.GIFT&&held.isNotEmpty())
        val willing=nearParcel&&(rest||phase==Phase.GIFT)
        val atHand=if(phase==Phase.GIFT)focus else carry
        rim.pose(atHand+V(.0,.0,.009),spin(x=-.31,z=t*.65),
            if(armed)4.32+pinch*1.03 else 5.2+.33*sin(5*t),armed||willing)
        for(i in contactSpark.indices){
            val a=PI*i/3+.31*t
            val r=.037+.033*(age/.225).unit()
            contactSpark[i].pose(atHand+V(r*cos(a),.91*r*sin(a),.027),
                spin(z=a),.74*pulse(age,.225),grasp&&age<.225)
        }
        val lockedRoof=pulling&&target in 0..7
        if(lockedRoof){
            val tip=mouths[target]
            val face=atan2(ride.origin.x-tip.x,ride.origin.z-tip.z)
            val nod=pulse(t-lockTime,.28)
            val dist=(tip-ride.origin).length().coerceIn(1.4,3.6)
            lockHalo.pose(tip+V(.0,.012,.002),spin(x=-1.23,y=face),(.030+.007*nod)*dist/.011)
            lockStar.pose(tip+V(.0,.054*dist,.0),spin(y=face,z=.21*sin(5*t)),(.73+.32*nod)*dist)
        }else{lockHalo.shown=false;lockStar.shown=false}
        pack.pose(carry,giftRot,(if(flying).816+.184*smooth(fn*2.0) else .816)*rp*vanish*(1-.099*pinch+.053*(if(grasp)pulse(age-.121,.151) else .0))*(1.0+.055*k+.216*pulse(fn,1.0)*(if(flying)1 else 0)),rest||pulling||flying)
        if(flying){
            val gain=(power/.169).unit()
            val energy=Resonance.read(Resonance.effects.getValue("send"),age)
            val flash=(.53+.236*gain+.246*energy)*pop(age/.182)*(1-smooth((age-.109)/.179))
            snap.pose(start+V(.0,.021,-.049),spin(x=-.236,y=-.17*sense,z=-.24+age*1.5),flash,age<.291)
            val glint=Resonance.read(Resonance.effects.getValue("starwake"),age-.258*speed)
            dart.pose(V(.0,.012,.0),spin(z=age*3.4),(.714+glint*.373+gain*.19)*pulse(fn,.997))
        }else{snap.shown=false;dart.shown=false}
        ride.paint(t,fn){u->flight(u,start,end,power)}
        val emitDots=pulling&&effort>Town.SHORT||flying
        val markSize=when(target){
            Town.TREE,Town.CLOCK,Town.MAIL,Town.CUB,Town.STAG,Town.TRAIN -> .139
            Town.HARE,Town.FOX,Town.SNOW,Town.RINK -> .087
            else -> .061
        }
        catchlight.pose(aimPoint+V(.0,.0,.061),spin(x=-.224,y=atan2(-aimPoint.x,-aimPoint.z)),
            markSize*100*(.948+.056*cos(t*6.17)),target>=COUNT&&pulling&&effort>.012)
        for(i in guide.indices) {
            val u=if(flying)fn-(i+1)*.022 else (.72+i+.43*(time*3%1))/(guide.size+.89)
            val a=if(flying)flight(u,start,end,power) else flight(u,carry,aimPoint,effort)
            guide[i].pose(a,identity,if(flying).89-i*.049 else .447+.31*u,emitDots&&u>0)
        }
        val phraseAge=t-lastPhrase
        val returning=phase==Phase.THANKS
        mug.pose3(V(.249,-.0743,.5374),spin(.0,PI,.128*sin(t*1.33)),V(.091+.017*sin(t*.747),.198+.026*cos(t*1.631),.094))
        skyScore.paint()
        lighting.update()
        choir.paint()
        guests.paint()
        signature.paint()
        val beat=skyScore.energy
        for(i in 0 until COUNT){
            val since=t-fired[i]
            val hot=t-bounce[i]
            val locked=target==i&&(pulling||flying)
            val j=Town.column(i)
            val roofTime=t-bonusTimes[6]
            val shrug=if(i==roofIndex).061*exp(-2.5*roofTime)*sin(roofTime*20.0) else .0
            val sing=skyScore.level[i]
            val answer=pulse(hot,.923)
            if(lit[i]||mail.active||mail.recent(i)){
                val rise=if(!lit[i])1.0 else pop(since/.604)
                val live=mail.popAt(i)
                val spring=max(answer,live)
                cards[i].pose(mailSlots[i]+V(.0,.016*spring-.029*(1-rise),-.074*spring),
                    spin(-.087+.254*spring,PI-.058*sin(i*4.37),.099*sin(i*4.128+.663)+.124*spring),rise*(.642+.039*live))
                seals[i].pose(V(.0,.0,.023),identity,.814+6.144*spring+.931*sing)
            }else cards[i].shown=false
            val lantern=sing
            waltz[i].pose(homes[i]+V(.0,.253*Town.size(i),.146*Town.size(i)),identity,
                .397+lantern*.631,lit[i]&&sing>.087)
            val step=.013*pulse(hot,.346)+.009*sing
            val wave=if(inConcert).013*sin(songTime*PI/Town.TICK+1.0*i) else .0
            val turn=Valley.turns[i]
            val y=Valley.chimneys[i]
            houses[i].pose(homes[i]+V(.0,step*.41,.0),spin(y=turn,z=shrug+wave*.61+.011*sin(15*hot)*exp(-4*hot)),Town.size(i))
            light[i].shown=lit[i]
            garlands[i].pose(V(Valley.offsets[i],.0,if(i==4).033 else .014),identity,1.0,lit[i])
            halos[i].pose(V(.0,y,.0),identity,1.0,locked||hot<.594||sing>.48)
            windows.pose(i,since,hot,sing,locked)
            val peek=if(lit[i]) 1.0-smooth((since-1.12)/.58)*.186 else .0
            val f=if(locked).0 else pop(since/.36)*(peek+.148+.139*sing)
            friends[i].pose(V(.0,y+.048*peek-.081*(1-pop(since/.41))+.025*sing+.004*sin(t*2+i),.014),
                spin(-.149,.144*sin(t*1.42+i),.089*sin(t*2.66+i)+.207*pulse(hot,.74)+.136*sing),f,lit[i])
            if(!lit[i]&&i>=5){
                // On the hillside the same resident peeks through a side window,
                // ducks on approach, then reappears in the chimney with the mail.
                val round=(t+arrivals[i-5])%10.35
                val k0=if(locked).0 else smooth(round/.77)*(1-smooth((round-3.42)/.735))
                val a0=if(i==6)-.088 else if(i==7).073 else -.075
                friends[i].pose(V(Valley.offsets[i]+a0,.059+.046*k0+.004*sin(t*2.67+i),.134+.021*k0),
                    spin(-.117,.263*sin(t*2.31+i),.175*sin(t*1.93+i)),.689*k0)
            }
            waiting[i].pose(V(0.0,y+.062+.008*sin(t*2.8+i),.019),
                spin(y=.58*sin(t*1.68+i),z=.141*sin(3*t+i)),if(locked)3.94 else 2.26+.29*sin(t*2.91+i),!lit[i]&&!(flying&&target==i)&&(!starGuide.last||starGuide.house!=i)&&starGuide.remaining!=i)
            val u=((hot-.075)/1.54).unit()
            val distance=if(j>=1)-.159 else .159
            val offset=V(distance*(u*1.5+.11*sin(u*8+i)),.079+.721*u*(1-u)-.196*u,.035+.114*u)
            gifts[i].pose(mouths[i]+offset,spin(.047,sin(u*PI)*.77,if(i==1||i==6)-.25+.38*sin(u*9) else .31*sin(i+u*9)+u*PI*2),1.27*pop(u/.22)*(1-smooth((u-.62)/.38)),hot<1.72&&since>1.93)
        }
        // A shooting star passes the tune across the actual room in delivery order.
        val duet=measure>0 && phraseAge<1.34
        for(i in baton.indices){
            val a=(phraseAge-.013*i)/.799
            val spark=baton[i]
            if(!duet||a<=0||a>=1){spark.shown=false;continue}
            val from=mouths[order[measure-1]]+V(.0,.061,.033)
            val to=mouths[singer]+V(.0,.054,.033)
            val point=arc(from,to,smooth(a),if(measure%2==0).129 else .166)
            val pp=point+V(.0,.019*sin(a*14.0+i*.17),.062*sin(a*PI))
            val r=if(i==0)2.27 else .627-.036*i
            spark.pose(pp,spin(z=a*4.33),r*(.3+.7*sin(PI*a)))
        }
        val isTree=phase==Phase.TREE
        val opening=phase==Phase.OPEN
        val flyBack=returning
        val wrapping=phase==Phase.GIFT
        val delivery=smooth((age-.998)/.743)
        val grown=if(isTree)1.0 else if(opening)pop((age-.103)/.668) else 0.0
        val settling=if(flyBack)homecoming.squeeze else if(wrapping)-.241*pulse(age,.151) else .0
        val stay=received+V(0.0,.003*cos(t*2.6)-.019*settling,.007*settling)
        val destinationSide=if((order.firstOrNull()?:2) in listOf(0,1,5))-1.0 else 1.0
        val side=V(.332*destinationSide,-.202+.003*sin(t*1.6),-.488)
        val p=if(flyBack)arc(Homecoming.high,stay,delivery,.069)
            else if(isTree)treeAt?:stay.mix(side,smooth((age-.26)/1.19)) else stay
        val revolve=if(flyBack)-1.18*(1-delivery)-.329*sin(PI*2*delivery) else .089*sin(t*1.36)
        val size=if(flyBack)pop((age-.951)/.396) else if(isTree)1.0-.318*smooth(age/1.18) else 1.0
        val handoff=.122+revolve
        val rocking=if(wrapping).041*sin(t*3.58) else if(flyBack).231*sin(2.0*PI*delivery)+.09*settling else .0
        bonus.pose(p,spin(-.06+.123*settling,handoff,rocking),size*1.115,flyBack||wrapping||opening||isTree)
        homecoming.paint(handoff,if(wrapping)(unwrap.length()/.051).unit() else .0)
        val off=if(opening)smooth(age/.6) else if(isTree)1.0 else 0.0
        val moveLid=unwrap*(1-off)
        top.pose(moveLid+V(.149*off,.030+off*.105+.049*sin(PI*off)+.0045*settling,.006*off),spin(.89*off,.1*off,-1.33*off-moveLid.x*4),1-smooth((off-.51)/.49))
        pine.pose(V(0.0,.019,0.0),spin(z=.026*sin(t*2.07)),grown*.926)
        topper.pose(V(0.0,.194,0.0),spin(y=.42*sin(2*t),z=.07*sin(3*t)),(1.02+.22*pulse(t-replay-11.0,.71))*(if(opening)pop((age-.359)/.318) else 1.0))
        val mark=if(isTree)bonus.p+V(0.0,.113,0.0) else if(wrapping)bonus.p else carry
        val markT=(t%3.38)/3.38
        locator.pose(mark+V(0.0,.002,-.008),spin(-.19),5.41+2.16*markT,markT<.39&&(wrapping||rest&&sent==0)&&held.isEmpty()&&!nearParcel)
        for(i in tags.indices){
            val slot=order.indexOf(i).coerceAtLeast(0)
            val row=if(slot<4)0 else if(slot<7)1 else 2
            val angle=when(row){0->(slot-1.5)*.665;1->(slot-5)*.76;else->0.0}
            val radius=.076-.0188*row
            val tagPos=V(sin(angle)*radius,.038+row*.05+.009*abs(angle),cos(angle)*radius)
            val twinkle=if(singer==i)beat else .0
            val placed=homecoming.decorate(slot,i,tagPos)
            tags[i].pose(tagPos,spin(y=angle*.69,z=.138*sin(t*3+i)),(.97+.69*twinkle)*placed,lit[i]&&grown>0)
        }
        starGuide.paint()
        mail.paint()
        keepsakes.paint()
        scenery(beat)
        val st=time-frost
        pile.pose(Town.snow,spin(y=-.321),1.0-smooth(st/.129)+smooth((st-2.682)/.483))
        snowman.pose(drift+V(0.0,-.049,0.0),spin(-.045,.33*sin(t*2.64),.12*sin(st*8.7)),pop((st-.024)/.341)*(1-smooth((st-2.411)/.612)),st<3.1)
        val b=time-fling
        val g=(b/.84).unit()
        val rad=if(opening||isTree).165 else .21
        val impact=if(end.z<-.783)end-ride.origin else end
        wave.pose(impact+V(0.0,.016,0.0),spin(-1.26),2.5+g*19,b<.46)
        for(i in burst.indices) {
            val a=i*2.399+fling
            val v=rad*(.5+.159*(i%4))
            val drift=V(cos(a)*v*g,(.55+.23*(i%5))*v*2.22*g-.32*g*g,sin(a)*v*g)
            burst[i].pose(impact+drift,spin(z=a+g*5),(.49+.23*(i%4))*(1-g*g),b<.84)
        }
        for(i in flakes.indices){
            val fall=(t*(.044+i*.012)+i*.37)%1.0
            flakes[i].pose(V(.056*sin(t*.57+i),.39-.78*fall,-1.396+i*.218),spin(y=.17*sin(t*.136+i)),.93-i*.093)
        }
    }
    private fun scenery(beat:Double){
        val t=time
        val firTime=t-bonusTimes[0]
        val rinkTime=t-bonusTimes[3]
        val cometTime=t-bonusTimes[5]
        val slideTime=t-bonusTimes[6]
        val bell=if(inConcert).041*beat else .0
        spruce.pose(Town.evergreen,spin(y=.086*sin(t*.83),z=.27*sin(firTime*12.6)*exp(-1.48*firTime)+bell),1.0)
        firGlow.shown=true
        evening.pose(t,beat)
        chimes.pose(beat)
        residents.pose()
        charms.pose()
        parade.pose()
        iceMarker.pose(skater(t)+V(.0,.013,.0),identity,3.8+.36*sin(2.7*t))
        for(i in skateMarks.indices){
            val j=i/2
            val lag=.137+j*.218
            val pos=skater(t-lag)+V(.016*(if(j%2==0)1 else -1),.008,.0)
            val shine=(1-.169*j)*(.63+.27*sin(t*5.1-j))* (1+1.5*pulse(rinkTime-lag,1.738))
            skateMarks[i].pose(pos,spin(-.44,.0,t*2.1+j),shine*if(i%2==0)1.439 else .333)
        }
        val skating=t*2*PI/6.97
        val spinTime=((rinkTime-.083)/1.32).unit()
        val leap=sin(PI*spinTime)*.654
        val twirl=SnowSteps.beat(5,(t+1.71)%6.97,duration=.316)*(if(rinkTime>3.776)1 else 0)
        val tip=.219*sin(skating)-.248*leap+.142*twirl
        ice.dress(rinkTime,leap,tip)
        val glide=skater(t)+V(.0,.052*leap+.023*beat+.012*twirl,.0)
        runner.pose(glide,spin(x=-.086+.226*leap,
            y=-.218+.531*cos(skating)+2*PI*smooth(spinTime),
            z=tip),1.061+.071*leap)
        val slide=(rinkTime/2.56).unit()
        val a=slide*PI*3.0
        skate.pose(glide+V(.094*sin(a),.144+.066*abs(sin(a))-.125*smooth(slide),.073*cos(a)),
            spin(.06,slide*PI*5,.307*sin(a)),.77*pop(slide/.18)*(1-smooth((slide-.827)/.173)),slide<1)
        val ft=min(firTime,slideTime)
        for(i in dust.indices){
            val a=i*2.39996;val u=((ft-i*.05)/.935).unit()
            val base=if(firTime<slideTime||roofIndex<0) Town.evergreen+V(.0,.336+.055*sin(a),.09)
                else homes[roofIndex]+V(.0,.298,.126)*Town.size(roofIndex)
            val offset=V(cos(a)*(.027+u*.164),u*.21-u*u*.57,.052+u*.117*sin(a)+.028)
            dust[i].pose(base+offset,spin(t*.52,a,t),1.22*(1-u*u),u>0&&u<1)
        }
        for(i in bellFall.indices){
            val a=(firTime-.084*i)/1.59
            val x=(i-2)*.071
            val y=.298+.17*sin(4.12*a)-.42*a+.142*abs(sin(PI*3*a))*a
            bellFall[i].pose(Town.evergreen+V(x*(1.0+.238*a),y,.228+.071*a),
                spin(.0,t*(i%2-.5),x*6+.39*sin(t*15+i)),pop(a/.14)*(1-smooth((a-.61)/.38)),a>0&&a<1)
        }
        for(i in floats.indices){
            val a=slide-.029*i
            floats[i].pose(Town.ice+V(.192*sin(a*PI*2-.51),.04+.027*abs(sin(a*PI*3)),.088*sin(a*PI*3)),
                spin(z=t*4+i),1.46-i*.164,slide<1&&a>0&&a<.96)
        }
        val u=(cometTime/2.28).unit()
        comet.pose(arc(skyFrom,V(-1.68,.66,-2.51),u,.164),spin(z=4*u),pop(u/.126)*(1-smooth((u-.81)/.19)),u<1)
        val heldOn=phase==Phase.PULL||phase==Phase.ASSIST
        val extra=target>=COUNT&&heldOn
        val guideOn=seeking!=-1 && atRest
        val point=if(guideOn)intercept(seeking,t)+V(.0,if(seeking==Town.BIRD).078 else if(seeking==Town.RINK).093 else .124,.0) else Z
        guideStar.pose(point+V(.0,.011*sin(4.4*t),.0),spin(z=.25*sin(4.4*t)),if(seeking==Town.BIRD)5.3 else 4.1,guideOn)
        beacon.pose(point,identity,7.6+1.1*sin(4.4*t),guideOn)
        star.pose(if(extra)destination()+V(.0,.043,.0) else Z,spin(z=t*1.52),if(target==Town.TRAIN||target==Town.MAIL)5.31 else 3.18,extra)
        for(i in sparks.indices){
            val u1=if(inConcert) if(i==2&&songTime>7.399)12.0 else (songTime+i*.807)%2.65 else if(cometTime<2.56) cometTime-.487*i else 12.0
            val a=(u1/1.77).unit()
            val x=if(i==0)-1.759 else if(i==1)1.719 else .421
            sparks[i].pose(V(x,.764+.069*i-.172*a*a,-2.547),spin(z=.319*a),
                (1.0-(1-a).pow(4.0))*(1-smooth((a-.79)/.21)),a>0&&a<1.0)
        }
    }
}
