package art.yuletide.antlerpost.content

import android.content.pm.ApplicationInfo
import android.util.Log
import art.yuletide.antlerpost.platform.canTrackHands
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import art.yuletide.antlerpost.play.*
import com.pico.spatial.core.ecs.*
import com.pico.spatial.core.ecs.resource.*
import com.pico.spatial.core.math.*
import com.pico.spatial.tracking.hand.HandJoint
import com.pico.spatial.tracking.hand.HandPose
import com.pico.spatial.tracking.hand.HandTrackingProvider
import com.pico.spatial.tracking.hmd.HMDTrackingProvider
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import com.pico.spatial.ui.platform.LengthUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

private class Street(private val mesh:Map<String,MeshResource>,val music:SpatialScore,private val debug:Boolean,
                     private val arrival:Arrival?, private val desk:Desk, private val album:android.content.SharedPreferences, private val openDesk:()->Unit) {
    val root=Entity()
    private val anchorSpace=Entity()
    private val scene=Entity()
    private var turned=false
    private val valley=Entity()
    private val movingRoot=valley.pose()
    private var carriage=Z
    private var saved=album.getInt("stamps",0) and Finale.ALL
    private var buddies=album.getInt("friends",0)
    private var journal=album.getInt("photoJournal",0)
    private var checkpoint=album.getString("lastConcert","").orEmpty()
    private var trinkets=album.getInt("garland",0)
    private var song=album.getString("song","").orEmpty()
    private val game=Post(music::cue).apply {
        restoreStamps(saved);restoreBook(buddies,checkpoint);mail.restore(song);mail.studio.restore(journal);mail.garland.restore(trinkets)
    }
    private var mounts=album.getInt("placements",-1)
    private var introduced=album.getBoolean("postOfficeSeen",false)
    private val hands=DeliveryHands(game,::activate)
    private val keys=ArrayList<EnamelKey>()
    private val lights=HouseLights()
    private val actors=ArrayList<Miniature>(game.toys.size)
    private val hits=mutableMapOf<Long,String>()
    private val instructions:Postmark
    private val returnAddress:Postmark
    private var located=false
    private var good=.0
    private var elapsed=.0
    private var guessed=false
    private var closed=false
    private var state:Phase?=null
    private var priorTarget=-1
    init{
        game.keepsakes.restore(mounts,introduced)
        root.addChild(anchorSpace)
        anchorSpace.addChild(scene)
        scene.addChild(valley)
        scene.enabled=false
        val parents=mutableMapOf<String,Entity>()
        for(part in game.toys) {
            val obj=ModelEntity(mesh.getValue(part.shape),lights.material(part))
            (parents[part.parent]?:if(part.aboard)scene else valley).addChild(obj)
            parents[part.id]=obj
            val actor=Miniature(obj,part)
            actors.add(actor)
            actor.sync()
            when(part.id){
                "tug0","tug1" -> hit(obj,part.id,V(.105,.131,.112),V(.0,-.038,.0))
                "nose" -> hit(obj,"nose",V(.071,.069,.06))
                "parcel" -> hit(obj,"parcel",V(.132,.131,.118),V(0.0,.011))
                "reply" -> hit(obj,"reply",V(.139,.128,.124),V(0.0,.004))
                "replyLid"->hit(obj,"reply",V(.119,.078,.113),V(.0,.022))
                "tree" -> hit(obj,"tree",V(.196,.227,.188),V(0.0,.112))
                "clock" -> hit(obj,"clock",V(.298,.856,.249),V(0.0,.477))
                "spruce" -> hit(obj,"spruce",V(.531,.804,.462),V(.0,.418))
                "train" -> hit(obj,"train",V(.194,.127,.107),V(.0,.037))
                "wagon0","wagon1"->hit(obj,"train",V(.133,.106,.094),V(.0,.031))
                "letterStar"->hit(obj,"letterStar",V(.035,.035,.014))
                "pawStar"->hit(obj,"pawStar",V(.032,.032,.02))
                "cubby"->hit(obj,"cubby",V(.124,.235,.112),V(.0,.109))
                "fawn"->hit(obj,"fawn",V(.212,.265,.141),V(.0,.022))
                "ledgerScout"->hit(obj,"scout",V(.078,.068,.079),V(.0,.012))
                "runner"->hit(obj,"rink",V(.132,.163,.11),V(.0,.078,.0))
                "robin0","robin1","robin2"->hit(obj,if(part.id=="robin0")"robin" else part.id,V(.119,.101,.143),V(.0,.012))
                "fox"->hit(obj,"fox",V(.119,.146,.163),V(.0,.077,.021))
                "hare"->hit(obj,"hare",V(.102,.187,.101),V(.0,.086))
                "postie"->hit(obj,"postie",V(.116,.187,.112),V(.0,.084))
                "driftPile"->hit(obj,"snow",V(.19,.101,.136),V(.0,.031))
                else->if(part.id.startsWith("fingerPresent")||part.id.startsWith("fingerHook")&&!part.id.startsWith("fingerHookGlow")){
                    hit(obj,part.id,V(.069,.067,.056))
                }else if(part.id.startsWith("railGem")){
                    hit(obj,part.id,V(.064,.066,.042))
                }else if(part.id.startsWith("house")){
                    hit(obj,part.id,V(.341,.529,.203),V(.0,.249,.004))
                }
            }
        }
        for(i in 0..1){
            val button=Entity().also {scene.addChild(it);it.pose().position=game.ride.arrow(i).pico()}
            hit(button,"sled$i",V(.066,.056,.033))
        }
        val pond=Entity().also {valley.addChild(it);it.pose().position=(Town.ice*Town.WORLD).pico()}
        hit(pond,"rink",V(.362,.084,.158)*Town.WORLD)
        // Stable hit surfaces do not bob away while an envelope is being
        // played. All eight keys work before the first delivery.
        fun place(name:String,v:V,size:V){
            val surface=Entity()
            scene.addChild(surface)
            surface.pose().position=(v*Town.WORLD).pico()
            hit(surface,name,size*Town.WORLD)
        }
        for(i in 0..7)place("replyNote$i",SnowMail.shelf(i),V(.129,.097,.042))
        place("postWing",SnowMail.emblem,V(.114,.105,.049))
        for(i in 0..1)place("porch$i",SnowMail.lamps[i],V(.062,.085,.066))
        place("stocking",Garland.sock,V(.063,.083,.043))
        for(i in 0..5)place("rhyme$i",Garland.hook[i],V(.071,.059,.041))
        place("brass",SnowMail.lamps[2],V(.153,.086,.046))
        place("paperStack",SnowMail.paper,V(.095,.042,.054))
        place("quill",SnowMail.pen,V(.086,.057,.052))
        place("warmCup",SnowMail.cup,V(.081,.073,.056))
        place("postScale",SnowMail.weight,V(.089,.071,.054))
        place("camera",Photograph.camera,V(.097,.071,.058))
        for(i in 0..7)place("giftBox$i",SnowMail.boxes[i],V(if(i==2).078 else .109,if(i==7).079 else .101,.085))
        returnAddress=Postmark(scene,true)
        instructions=Postmark(scene)
        // The two captions are render-only. These are the only near UI targets.
        for(i in DeckKeys.names.indices){
            val pad=EnamelKey(scene,i)
            keys.add(pad)
            hit(pad.key,DeckKeys.names[i],DeckKeys.extent(i))
        }
        returnAddress.sync(game)
        instructions.sync(game)
        if(debug)Log.i("AntlerPost","Built "+actors.size+" actors from "+mesh.size+" meshes with "+hits.size+" targets")
    }
    private fun hit(e:Entity,key:String,extent:V,at:V=Z){
        e.setName(key)
        val shape=ShapeResource.createBox(extent.pico()).offsetByTranslation(at.pico())
        e.components.set(CollisionComponent(listOf(shape),PhysicsMaterialResource()))
        e.components.set(InteractableComponent())
        hits[e.getUUID()]=key
    }
    private fun key(e:Entity?)=if(e==null||!located||closed)null else hits[e.getUUID()]
    // A seated visit is an explicit snap of the set around the tracking
    // anchor. There is no moving camera or continuous artificial turn.
    private fun faceOffice(show:Boolean){
        if(show==turned)return
        hands.interrupt()
        turned=show
        if(show)game.keepsakes.visit()
        scene.pose().quaternion=spin(y=if(show)PI else .0).pico()
        if(debug)Log.i("AntlerPost","Facing office="+show)
    }
    fun tap(e:Entity?){
        val name=key(e)?:return
        if(name in DeckKeys.names)hands.rayKey(name) else activate(name)
    }
    private fun activate(it:String){
        if(it.startsWith("fingerHook")||it.startsWith("fingerPresent")){game.keepsakes.touch(it);return}
        if(it=="rearLeft"||it=="rearRight"){game.mail.side(if(it=="rearLeft")0 else 1);return}
        if(it=="paperStack"){game.tap(it);return}
        if(it=="mailbox" && (game.canResume||game.phase==Phase.TREE&&game.atRest)){
            if(Dispatch.replayLastThree().applyTo(game)){faceOffice(false);return}
        }
        if(debug)Log.i("AntlerPost","Tap "+it)
        if(it=="visitOffice"){
            if(game.atRest && !game.ride.moving){game.stopFinding();faceOffice(true)}
            else if(game.mail.active){desk.request();openDesk()}
            return
        }
        if(it=="officeAction"){
            val studio=game.mail.studio
            when{
                game.mail.active->game.mail.command(SnowMail.LEAVE)
                game.mail.selected>=0 && (!studio.invited||studio.printed)->{
                    val i=game.mail.selected
                    val lit=game.lit[i]
                    if(game.mail.useAddress(i)&&!lit)faceOffice(false)
                }
                studio.picture>0 && (!studio.invited||studio.printed)->{desk.request(2);openDesk()}
                else->game.tap("camera")
            }
            return
        }
        if(it=="postDoor"){
            if(turned||game.mail.active){
                game.mail.command(SnowMail.LEAVE)
                faceOffice(false)
            }else game.tap("postWing")
            return
        }
        if((it=="mailbox"||it=="collection") && game.held.isEmpty()){
            desk.request(if(it=="collection")1 else 0)
            if(debug)Log.i("AntlerPost","Desk open")
            openDesk()
        } else if(it=="pawStar"){
            if(game.lookingFor>=0&&game.atRest)hands.tap(Town.animalKeys[game.lookingFor])
        } else hands.tap(it)
    }
    fun drag(e:Entity?)=key(e)?.let {hands.drag(it)}
    fun move(v:V)=hands.shift(v)
    fun drop(cancel:Boolean)=hands.drop(cancel)
    // Map joint names explicitly. No assumptions about list order or a
    // contiguous stream of joints during partial occlusion.
    private val left=arrayOfNulls<V>(21)
    private val right=arrayOfNulls<V>(21)
    private fun fingers(h:HandPose?,pose:Array<V?>):Fingers?{
        if(h==null)return null
        pose.fill(null)
        for(j in h.handJoints){
            val at=when(j.index){
                HandJoint.Index.WRIST->0
                HandJoint.Index.THUMB_METACARPAL->1
                HandJoint.Index.THUMB_PROXIMAL->2
                HandJoint.Index.THUMB_DISTAL->3
                HandJoint.Index.THUMB_TIP->4
                HandJoint.Index.INDEX_PROXIMAL->5
                HandJoint.Index.INDEX_INTERMEDIATE->6
                HandJoint.Index.INDEX_DISTAL->7
                HandJoint.Index.INDEX_TIP->8
                HandJoint.Index.MIDDLE_PROXIMAL->9
                HandJoint.Index.MIDDLE_INTERMEDIATE->10
                HandJoint.Index.MIDDLE_DISTAL->11
                HandJoint.Index.MIDDLE_TIP->12
                HandJoint.Index.RING_PROXIMAL->13
                HandJoint.Index.RING_INTERMEDIATE->14
                HandJoint.Index.RING_DISTAL->15
                HandJoint.Index.RING_TIP->16
                HandJoint.Index.LITTLE_PROXIMAL->17
                HandJoint.Index.LITTLE_INTERMEDIATE->18
                HandJoint.Index.LITTLE_DISTAL->19
                HandJoint.Index.LITTLE_TIP->20
                else->continue
            }
            val point=scene.convertPositionFrom(j.position,null).vec()
            if(point.sane()&&point.length()<2.1)pose[at]=point
        }
        return Fingers(pose[8]?:return null,pose[4]?:return null,pose)
    }
    fun frame(dt:Double,head:HMDTrackingProvider,sensor:HandTrackingProvider?) {
        if(closed)return
        elapsed+=dt
        val eye=head.latestData.hmdPose
        val valid=eye.position.y>.31f && eye.position.y.isFinite()
        if(!located||guessed) {
            good=if(valid)good+dt else 0.0
            if(good>.118||(!located&&elapsed>1.14)){
                val direction=eye.rotation.rotateVector(Vector3(0f,0f,-1f))
                val yaw=if(valid)atan2(-direction.x,-direction.z) else 0f
                val origin=if(valid)eye.position else Vector3(0f,1.33f,0f)
                val anchor=Vector3(origin.x-.021f*sin(yaw),origin.y+.016f,origin.z-.021f*cos(yaw))
                anchorSpace.pose().apply {
                    position=root.convertPositionFrom(anchor,null)
                    quaternion=root.convertRotationFrom(Quat(Vector3(0f,1f,0f),yaw),null)
                }
                scene.enabled=true;located=true;guessed=!valid
                arrival?.retire()
                if(debug)Log.i("AntlerPost","Placed stage, tracked="+valid)
            }
            if(!located)return
        }
        if(valid){
            val pos=scene.convertPositionFrom(eye.position,null).vec()
            val facing=scene.convertRotationFrom(eye.rotation,null)
            val right=facing.rotateVector(Vector3(1f,0f,0f)).vec()
            game.keepsakes.look(facing.rotateVector(Vector3(0f,0f,-1f)).z.toDouble())
            if(pos.sane()&&right.sane())music.listener=Listener(pos,right,game.ride.origin)
        }
        game.trackingAllowed=canTrackHands.value
        val h=try { sensor?.latestData } catch (_: SecurityException) { null }
        hands.sample(fingers(h?.left,left),fingers(h?.right,right),dt)
        if(game.mail.active)game.keepsakes.visit()
        game.update(if(game.inConcert)music.animationStep(game.songTime,dt) else dt)
        desk.sync(game,dt)?.let {
            if(it==Dispatch.visit()){game.stopFinding();faceOffice(true)}else if(turned)faceOffice(false)
            if(debug)Log.i("AntlerPost","Desk delivered $it")
        }
        if(saved!=game.stamps || buddies!=game.pals || checkpoint!=game.bookmark || song!=game.mail.saved || journal!=game.mail.studio.journal || trinkets!=game.mail.garland.memory||
            mounts!=game.keepsakes.places||introduced!=game.keepsakes.introduced){
            mounts=game.keepsakes.places;introduced=game.keepsakes.introduced
            saved=game.stamps;buddies=game.pals;checkpoint=game.bookmark
            song=game.mail.saved;journal=game.mail.studio.journal;trinkets=game.mail.garland.memory
            album.edit().putInt("stamps",saved).putInt("friends",buddies)
                .putString("lastConcert",checkpoint).putString("song",song).putInt("photoJournal",journal).putInt("garland",trinkets)
                .putInt("placements",mounts).putBoolean("postOfficeSeen",introduced).apply()
            if(debug)Log.i("AntlerPost","Album bits="+saved+" buddies="+buddies+" checkpoint="+checkpoint)
        }
        if(carriage!=game.ride.origin){
            carriage=game.ride.origin
            movingRoot.position=(carriage*(-Town.WORLD)).pico()
        }
        lights.sync(game.lighting)
        for(i in actors.indices)actors[i].sync()
        for(i in keys.indices)keys[i].sync(game,hands.press(i))
        returnAddress.sync(game)
        instructions.sync(game)
        if(debug&&(game.phase!=state||priorTarget!=game.target)){
            state=game.phase;priorTarget=game.target
            Log.i("AntlerPost","Phase "+game.phase+" target="+game.target+" route="+game.order.joinToString("")+" extras="+game.discovered.count{it})
        }
    }
    fun pause(paused:Boolean){
        if(paused)hands.interrupt()
        music.pause(paused)
    }
    fun close(){
        if(closed)return
        closed=true;desk.detach();hands.interrupt();music.close()
        runCatching{scene.enabled=false}
        returnAddress.close()
        instructions.close()
        keys.forEach{it.close()}
        arrival?.close()
        mesh.values.forEach {runCatching {it.close()}}
        lights.close()
    }
}

@Composable
internal fun HomeStage(desk:Desk){
    val nav=LocalSpatialNavigator.current
    val host=LocalContext.current
    val app=host.applicationContext
    val meters=LocalPhysicalLengthConverter.current
    val life=LocalLifecycleOwner.current.lifecycle
    val head=remember { HMDTrackingProvider() }
    var hands by remember { mutableStateOf<HandTrackingProvider?>(null) }
    var stage by remember { mutableStateOf<Street?>(null) }
    var playing by remember { mutableStateOf(life.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(life){
        val observer=LifecycleEventObserver { _, event ->
            if(event==Lifecycle.Event.ON_START)playing=true
            if(event==Lifecycle.Event.ON_STOP)playing=false
        }
        life.addObserver(observer)
        head.start()
        onDispose {
            life.removeObserver(observer)
            head.stop();stage?.close()
        }
    }
    val enableHands = canTrackHands.value && playing
    DisposableEffect(enableHands) {
        val provider = if(enableHands) try {
            HandTrackingProvider().also { it.start() }
        } catch (_: RuntimeException) { null } else null
        hands = provider
        onDispose {
            hands = null
            if(provider!=null)runCatching { provider.stop() }
        }
    }
    SpatialView(modifier=Modifier.fillMaxSize()
        .pointerInput(stage){
            detectSpatialTapGesture(host,targetedToEntity=TargetEntity.any()){stage?.tap(it.targetEntity)}
        }.pointerInput(stage,meters){
            val step=meters.dpToLength(1.dp,LengthUnit.Meters)/density
            detectSpatialDragGesture(host,targetedToEntity=TargetEntity.any(),
                onDragStart={_,event->stage?.drag(event.targetEntity)},
                onDragEnd={stage?.drop(false)},onDragCancel={stage?.drop(true)}){
                val d=it.dragAmount
                stage?.move(V((d.x*step).toDouble(),(-d.y*step).toDouble(),(-d.z*step).toDouble()))
            }
        }
    ){content,_ ->
        val debug=(app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE)!=0
        val stamp=android.os.SystemClock.elapsedRealtime()
        val (buffer,bank,gloves)=withContext(Dispatchers.IO){
            Triple(app.assets.open("toys.bin").use{it.readBytes()},readMusic(app),app.assets.open("winter.bin").use{it.readBytes()})
        }
        if(debug)Log.i("AntlerPost","Loaded "+buffer.size+" bytes in "+(android.os.SystemClock.elapsedRealtime()-stamp)+" ms")
        val opening=Entity()
        content.addEntity(opening)
        var arrival:Arrival?=null
        val shapes=try{
            val wardrobe=buildMiniatures(gloves){_,_->}
            buildMiniatures(buffer){loaded,fraction->
                if(arrival==null)arrival=Arrival(opening,loaded)
                arrival?.advance(head,fraction)
            }+wardrobe
        }catch(failure:Throwable){
            arrival?.close()
            throw failure
        }
        if(debug)Log.i("AntlerPost","Native meshes ready in "+(android.os.SystemClock.elapsedRealtime()-stamp)+" ms")
        val music=SpatialScore(bank,debug)
        val street=Street(shapes,music,debug,arrival,desk,app.getSharedPreferences("postmarks",0)){ nav.openWindowContainer(Desk.MAIL,"mail") }
        content.addEntity(street.root)
        music.start()
        stage=street
    }
    LaunchedEffect(stage,playing){
        val town=stage?:return@LaunchedEffect
        town.pause(!playing)
        if(playing){
            var previous=withFrameNanos{it}
            while(true){
                val now=withFrameNanos{it}
                town.frame(((now-previous)*1e-9).coerceIn(.0001,.37),head,hands)
                previous=now
            }
        }
    }
}
