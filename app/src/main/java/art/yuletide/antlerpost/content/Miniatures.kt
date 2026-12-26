package art.yuletide.antlerpost.content

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import art.yuletide.antlerpost.play.*
import com.pico.spatial.core.ecs.*
import com.pico.spatial.core.ecs.resource.*
import com.pico.spatial.core.math.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

internal fun V.pico()=Vector3(x.toFloat(),y.toFloat(),z.toFloat())
internal fun Vector3.vec()=V(x.toDouble(),y.toDouble(),z.toDouble())
internal fun Spin.pico()=Quat(x.toFloat(),y.toFloat(),z.toFloat(),w.toFloat())
internal fun Entity.pose()=components.get<TransformComponent>()?:TransformComponent().also {components.set(it)}
internal fun enamel(translucent:Boolean=false)=
    UnlitMaterial.create(if(translucent)BlendingMode.TRANSPARENT else BlendingMode.OPAQUE).apply{
        setBaseColor(Color4(1f,1f,1f,1f))
        setCullingMode(MaterialCullingMode.NONE)
        setApplyToneMapping(false)
        if(translucent)setDepthWrite(false)
    }

internal fun isHalo(id:String)=id.startsWith("glare")||id.startsWith("aura")

/** Radial light and contact shadows use shared, tiny textures. The light groups
 * share unlit materials and the baked colour at every vertex. */
internal class Mist(val shadow:Boolean){
    private val texture:TextureResource
    val material:UnlitMaterial
    init{
        val w=96
        val values=IntArray(w*w){k->
            val x=(k%w+.5)*2/w-1
            val y=(k/w+.5)*2/w-1
            val d=hypot(x,y)
            val f=if(shadow).49*(1-smooth((d-.08)/.92))
                else (.67*exp(-3.86*d)+.212*exp(-49*d*d)+.32*exp(-1.84*d))*(1-smooth((d-.634)/.366))
            // Bitmap premultiplies ARGB before upload. Put the additive
            // falloff in RGB once to retain the thin luminous tails.
            val a=if(shadow)(255*f.unit()).roundToInt() else 255
            val l=if(shadow)255 else (255*(.783*f.unit()).pow(.49)).roundToInt()
            (a shl 24) or (l shl 16) or (l shl 8) or l
        }
        val pixels=Bitmap.createBitmap(values,w,w,Bitmap.Config.ARGB_8888)
        texture=TextureResource.create(pixels).apply{toGlobal()}
        material=UnlitMaterial.create(if(shadow)BlendingMode.TRANSPARENT else BlendingMode.ADD).apply{
            setCullingMode(MaterialCullingMode.NONE)
            setApplyToneMapping(false)
            setBaseColor(Color4(1f,1f,1f,1f))
            setBaseColorTexture(texture)
            setDepthWrite(false)
        }
    }
    fun close(){
        runCatching{material.close()}
        runCatching{texture.close()}
    }
}

/** Little-endian directly uploadable meshes. Bounds, sRGB conversion and
 * UVs are prepared offline. No loops over millions of vertices at startup. */
internal suspend fun buildMiniatures(file:ByteArray, advance:(Map<String,MeshResource>,Double)->Unit): Map<String,MeshResource>{
    val b=ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN)
    require(b.int==0x364c4f50)
    val resources=linkedMapOf<String,MeshResource>()
    try{
        val total=b.int
        require(total in 1..1536)
        repeat(total){
            val length=b.int
            require(length in 1..112)
            val key=String(ByteArray(length).also{b.get(it)},Charsets.US_ASCII)
            val count=b.int
            val n=b.int
            require(count in 1..65535&&n in 3..1048576&&n%3==0&&!resources.containsKey(key))
            val bounds=BoundingBox(Vector3(b.float,b.float,b.float),Vector3(b.float,b.float,b.float))
            val textured=isHalo(key)||key=="softShade"
            val stride=if(textured)24 else 16
            val source=b.position()
            val offset=source+count*stride
            require(offset+2*n<=file.size)
            resources[key]=RawMeshDescriptorBuilder().use { builder ->
                builder.streamLayout(RawMeshStreamLayout(bufferSlot=0,stride=stride))
                    .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.POSITION,MeshVertexAttributeType.FLOAT3))
                    .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.COLOR,MeshVertexAttributeType.UBYTE4,
                        isNormalized=true,recordByteOffset=12))
                if(textured)builder.streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.UV0,MeshVertexAttributeType.FLOAT2,recordByteOffset=16))
                builder.vertexCount(count).indexCount(n).indexType(MeshIndexSizeType.UNSIGNED_SHORT)
                    .boundingBox(bounds).addSubMesh(indexStart=0,indexCount=n,materialIndex=0,name=key)
                    .build().use { spec ->
                        RawMesh.create(spec).use { raw ->
                            check(raw.populateVertexBuffer(0){out->
                                out.put(file,source,stride*count);true
                            })
                            check(raw.populateIndicesBuffer{out->out.put(file,offset,n*2);true})
                            MeshResource.createWithRawMesh(raw,key)
                        }
                    }
            }
            b.position(offset+2*n)
            if(resources.size>=8 && ((resources.size-8)%4==0||resources.size==total)){
                advance(resources,resources.size.toDouble()/total)
                // Give the main dispatcher a chance to commit the previous
                // batch and handle input/lifecycle events during cold start.
                kotlinx.coroutines.delay(1)
            }
        }
        check(!b.hasRemaining())
        return resources
    }catch(ex:Throwable){
        resources.values.forEach{runCatching{it.close()}}
        throw ex
    }
}

internal class Miniature(val entity:Entity,private val toy:Toy) {
    private val transform=entity.pose()
    private var enabled=true
    private var oldPosition:V?=null
    private var oldRotation:Spin?=null
    private var oldScale:V?=null
    private var applied=-1.0
    fun sync(){
        if(enabled!=toy.shown){enabled=toy.shown;entity.enabled=enabled}
        if(!enabled)return
        val m=toy.magnification
        if(oldPosition!=toy.p||applied!=m){oldPosition=toy.p;transform.position=(toy.p*m).pico()}
        if(oldRotation!=toy.rot){oldRotation=toy.rot;transform.quaternion=toy.rot.pico()}
        if(oldScale!=toy.size||applied!=m){oldScale=toy.size;transform.scaleVector=(toy.size*m).pico()}
        applied=m
    }
}

/** Physical caption affixed to the sleigh rather than a head-locked overlay. */
internal class Postmark(container:Entity,private val back:Boolean=false){
    private val paper=enamel(true)
    private val mesh=MeshResource.createWithMeshModel(MeshModel(
        listOf(Vector3(-.216f,-.024f,0f),Vector3(.216f,-.024f,0f),Vector3(.216f,.024f,0f),Vector3(-.216f,.024f,0f)),
        listOf(0,1,2,0,2,3),
        uv0=listOf(Vector2(0f,0f),Vector2(1f,0f),Vector2(1f,1f),Vector2(0f,1f))
    ),name="Postmark")
    private val labels=linkedMapOf<String,TextureResource>()
    val sign=ModelEntity(mesh,paper).apply{
        setName("AntlerPostmark")
        container.addChild(this)
        pose().position=(V(.0,-.303,-.442)*Post.BOARD).pico()
        pose().scaleVector=scale(.634*Post.BOARD).pico()
        pose().quaternion=spin(x=-.601).pico()
        if(back){
            // Below the hooks and packages, above the two brass pulls.
            pose().position=(V(.0,-.307,.436)*Town.WORLD).pico()
            pose().quaternion=spin(-.587,PI).pico()
            pose().scaleVector=Vector3(2.314f,2.314f,2.314f)
        }
    }
    private var current=""
    private val names=addresses
    private val instruments=voices
    private val extra=listOf("松树","大钟","雪地","冰上的小企鹅","刺猬号邮车","星空","屋檐","邮差的帽檐","桥上的雪兔","追毛线的小狐狸","林间的驯鹿","提灯的小白熊","知更鸟")
    private val stories=listOf("松树抖落了金铃铛","咕咕鸟出来报时啦","雪人戴上了礼物帽","小企鹅用冰刀画了一颗心","刺猬号冒出爱心蒸汽","星星划过了小镇","屋檐上的雪滑下来啦","邮差答应了！去邮局拍合影","雪兔蹦出了一串爱心","小狐狸追着毛线转了个圈","驯鹿跳起来摇响颈铃","白熊举起灯笼鞠了个躬","知更鸟在空中唱和")
    private fun hint(p:Post):String {
        if(p.held.isEmpty()&&!p.ride.moving)p.keepsakes.hint?.let{return it}
        if(back&&p.atRest&&p.mail.step==SnowMail.Step.QUIET&&p.mail.sinceProp(5)>4.7&&
            p.mail.selected<0&&!p.mail.studio.posing&&!p.mail.garland.performing&&p.mail.topic<0)
            return "碰朋友的名字，听一封信"
        if(back||p.mail.active)return p.mail.caption(back)
        val n=p.order.size
        if(p.newPal>=0 && p.sincePal<2.7 && !p.inConcert && p.phase in listOf(Phase.READY,Phase.LAND,Phase.TREE))
            return if(p.bestFriends)"雪镇好朋友  ·  去收藏看合影" else "新朋友  "+p.palCount+"/6  ·  合奏时一起跳舞"
        if(p.lookingFor>=0 && p.atRest)return "点金星，或瞄准小动物送礼"
        if(p.signature.age<1.737&&!p.inConcert && (p.phase==Phase.READY || p.phase==Phase.TREE || p.phase==Phase.GIFT)){
            val count=p.signature.size
            if(count==4)return if(p.phase==Phase.TREE)"四声已记下，点树听回声" else "四声已记下，曲尾听回声"
            if(count>0 && (!p.choir.paired || p.signature.age<.61))return "鹿角回声  "+count+"/4  ·  再拨"+(4-count)+"下"
        }
        if(p.choir.paired&&p.choir.pairAge>.47&&!p.inConcert&&(p.phase==Phase.READY||p.phase==Phase.TREE||p.phase==Phase.GIFT)){
            return "两扇窗的和弦，结成了一朵雪花"
        }
        if(p.rail.age<1.091&&p.rail.last>=0&&(p.phase==Phase.READY||p.phase==Phase.TREE)){
            return names[p.rail.last]+"  ·  "+instruments[p.rail.last]+"回应你了"
        }
        if(p.phase==Phase.READY){
            if(p.ride.moving)return (if(p.ride.direction>0)"向右滑 · " else "向左滑 · ")+listOf("姜饼弯","松灯坡","鹿角邮站","雪兔桥","冰糖湾")[p.ride.stop+2]
            if(p.ride.atEdge)return "到站啦，拉另一边的铃回去"
            if(p.nearPause)return "礼物留在鹿角上，张开手再捏一次"
            if(p.nearParcel)return "捏住礼盒，往下拉"
            if(!p.trackingAllowed&&p.order.isEmpty()&&p.time in 2.2..8.0)return "裸手游玩需允许手部追踪"
            if(p.time-p.blockedAt<1.1)return "先松开手，再靠近礼盒捏一下"
            if(p.ride.sinceRing<1.29)return when(p.ride.motif){
                1->"拉左铃向左滑，松手出发"
                2->"拉右铃向右滑，松手出发"
                else->"双铃合奏 · 落下星星雪"
            }
        }
        if(p.phase==Phase.PULL&&p.target==-1)return "捏住啦！轻拉近，深拉远"
        if(p.phase==Phase.PULL&&p.target in 0..7&&p.starGuide.remaining<0)
            return (if(p.target<5)"前排 · " else "后排 · ")+names[p.target]+" · 松手送达"
        if(p.starGuide.remaining>=0)return p.starGuide.forecast
        return when(p.phase){
            Phase.PULL,Phase.ASSIST,Phase.FLY->when(val i=p.target){
                in 0..7 -> if(p.lit[i])names[i]+"  ·  再听一遍" else names[i]+"  ·  "+instruments[i]
                -1 -> "轻拉投前排，多拉一点投后排"
                else->"飞向"+extra[Town.extra(i)]
            }
            Phase.THANKS -> "全镇的回礼飞来啦"
            Phase.GIFT -> "捏住蝴蝶结，拉开回礼"
            Phase.OPEN -> "最后一份，藏着哪张邮票？"
            Phase.TREE -> when {
                p.held.isNotEmpty() -> "松手，把树留在这里"
                p.inConcert&&p.signature.reply.isNotEmpty()&&p.songTime>=Signature.START -> "听，这是你拨的四下"
                p.inConcert&&p.pals!=0 && p.songTime in 1.91..5.53 -> "你送过礼物的朋友来啦"
                p.mail.answering -> "听，邮局把你的回信唱回来了"
                p.inConcert&&p.songTime>=Town.cueAt(7) -> "终曲  ·  "+p.finale.title
                p.inConcert&&p.songTime>=Town.cueAt(4) -> p.finale.title+"  ·  "+instruments[p.singer]
                p.inConcert||p.lastNote<1.53 -> names[p.singer]+"  ·  "+instruments[p.singer]
                (p.songTime.toInt()-13)%13 < 6 -> "邮票 "+p.stampCount+"/3  ·  碰「续玩」继续送礼"
                (p.songTime.toInt()-13)%13 < 10 -> "点树重听，碰鼻子从头再来"
                else -> p.mail.nextSender+"来信了，碰「邮局」听听"
            }
            else->when{
                p.lastHit==Town.MAIL && p.mail.studio.printed && (p.phase==Phase.LAND||p.age<1.48)->"邮差把合影贴在了邮包里"
                p.lastHit>=8 && (p.phase==Phase.LAND||p.age<1.48)->stories[Town.extra(p.lastHit)]
                p.singer>=0&&p.lastNote<1.79->names[p.singer]+"  ·  "+instruments[p.singer]
                p.starGuide.kind>=0 -> p.starGuide.hint()
                n==7 -> "最后一份  ·  "+names[p.reserved]
                n==6 -> "剩两扇窗，拉住礼盒看谁压轴"
                p.shortRound&&n==5 -> "点红礼盒继续送，还差 "+(8-n)+" 份"
                n in 5..6 && p.age<6.5 -> "点红礼盒，留「"+Finale.forHouse(p.reserved).emblem+"」压轴"
                n>1&&n%2==0&&p.age in 1.12..5.2 &&p.lastHit<8 -> "两边各拨一下，召来星光雪花"
                n>0&&p.age in 1.12..5.2 &&p.lastHit<8 -> "拨四下鹿角，曲尾听回声"
                n>0&&p.age in 5.2..8.9 -> if(!p.bestFriends)"点小动物送礼，也能交朋友" else "拨四下鹿角，让小镇记住节奏"
                n==0||p.age>9 -> when((p.age/4.6).toInt()%5) {
                    0 ->if(n==0&&p.canResume)"碰「接着送」续上一局" else if(n==0)"手靠近礼盒，捏住往下拉" else "点红礼盒，帮小鹿送礼"
                    1 ->"看准金星，松手投向烟囱"

                    2 -> if(n==0)"第一份选领奏，最后一份换结尾" else "向外拉铃，换个位置"
                    3 -> p.mail.nextSender+"寄来一首歌，碰「邮局」去听"
                    else -> "也可以点雪屋，帮小鹿送礼"
                }
                else -> "点亮了 "+n+" / 8  ·  碰亮窗重听"
            }
        }
    }
    private fun texture(label:String,action:String,other:String):TextureResource {
        val b=Bitmap.createBitmap(864,96,Bitmap.Config.ARGB_8888)
        val c=Canvas(b)
        val ink=Paint(Paint.ANTI_ALIAS_FLAG)
        ink.shader=LinearGradient(0f,0f,0f,96f,0xf7184362.toInt(),0xf4091e3b.toInt(),Shader.TileMode.CLAMP)
        c.drawRoundRect(4f,4f,860f,92f,39f,39f,ink)
        ink.shader=null;ink.color=0xffffce7c.toInt()
        ink.style=Paint.Style.STROKE;ink.strokeWidth=2.5f
        c.drawRoundRect(7f,7f,857f,89f,35f,35f,ink)
        ink.style=Paint.Style.FILL
        val welcome=label.startsWith("鹿角快递")
        ink.textAlign=Paint.Align.CENTER;ink.typeface=Typeface.DEFAULT_BOLD
        if(!welcome&&action.isNotEmpty()){
            c.drawRoundRect(20f,16f,190f,80f,30f,30f,ink)
            c.drawRoundRect(674f,16f,844f,80f,30f,30f,ink)
            ink.color=0xff103149.toInt();ink.textSize=38f
            c.drawText(action,105f,47.5f-(ink.ascent()+ink.descent())*.5f,ink)
            c.drawText(other,759f,47.5f-(ink.ascent()+ink.descent())*.5f,ink)
        }
        ink.textSize=51f;ink.color=0xfffff3ce.toInt()
        val maxWidth=if(welcome||action.isEmpty())758f else 456f
        val w=ink.measureText(label)
        if(w>maxWidth*1.26f&&!welcome){
            val cut=when{
                label.length<2->1
                else->(label.length+1)/2
            }
            val a=label.take(cut);val z=label.drop(cut)
            ink.textSize=30f
            val width=maxOf(ink.measureText(a),ink.measureText(z))
            if(width>maxWidth)ink.textSize*=maxWidth/width
            val y=47.5f-(ink.ascent()+ink.descent())*.5f
            c.drawText(a,432f,y-17f,ink);c.drawText(z,432f,y+17f,ink)
        }else{
            if(w>maxWidth)ink.textSize*=maxWidth/w
            c.drawText(label,432f,47.5f-(ink.ascent()+ink.descent())*.5f,ink)
        }
        return TextureResource.create(b).apply { toGlobal() }
    }
    fun opening(){
        sign.pose().apply {
            position=Vector3(.0f,-.149f,-1.041f)
            scaleVector=Vector3(1.493f,1.493f,1.493f)
            quaternion=spin(x=-.103).pico()
        }
        show("鹿角快递  ·  三封冬夜来信")
    }
    fun sync(p:Post) {
        val live=p.phase!=Phase.FLY&&p.phase!=Phase.ASSIST &&
            (back||p.mail.active||p.phase!=Phase.READY||p.age<5.6||(!p.trackingAllowed&&p.time<8)||p.time-p.blockedAt<1.1||p.nearParcel||p.nearPause||
                p.keepsakes.hint!=null||p.ride.sinceRing<1.4||p.ride.moving||p.rail.age<1.1||p.canResume)
        if(sign.selfEnabled!=live)sign.enabled=live
        if(!live)return
        // A quiet strip of sky, out of the antlers' full swing.
        // Both surfaces stay in the scene and have no hit shape.
        val at=when {
            back->V(.0,.017,.735)
            else->V(-.067,.331,-1.076)
        }
        if(at!=captionAt){
            sign.pose().position=at.pico()
            sign.pose().quaternion=spin(x=if(back)-.048 else .295,y=if(back)PI else atan2(-at.x,-at.z)).pico()
            sign.pose().scaleVector=scale(if(back).81 else 1.13).pico()
            captionAt=at
        }
        show(hint(p))
    }
    private var captionAt:V?=null
    private fun show(text:String,action:String="",other:String=""){
        val key=action+other+text
        if(key==current)return
        val texture=labels.remove(key)?:texture(text,action,other)
        labels[key]=texture
        paper.setBaseColorTexture(texture)
        current=key
        // Keep the live label and the small working set. Repeatedly visiting
        // different animals should not retain a texture for every sentence.
        if(labels.size>26)labels.remove(labels.keys.first())?.close()
    }
    fun close() {
        labels.values.forEach{runCatching{it.close()}}
        labels.clear()
        runCatching{mesh.close()}
        runCatching{paper.close()}
    }
}

/** Each key owns its contact surface. The small downward travel is visual,
 * not a moving hit box. The board between keys is always empty. */
internal class EnamelKey(root:Entity,private val i:Int){
    private val paper=enamel(true)
    private val mesh=MeshResource.createWithMeshModel(MeshModel(
        listOf(Vector3(-.036f,-.018f,0f),Vector3(.036f,-.018f,0f),Vector3(.036f,.018f,0f),Vector3(-.036f,.018f,0f)),
        listOf(0,1,2,0,2,3),uv0=listOf(Vector2(0f,0f),Vector2(1f,0f),Vector2(1f,1f),Vector2(0f,1f))
    ),name="SledKey$i")
    val key=Entity().also {
        root.addChild(it);it.pose().position=DeckKeys.centers[i].pico();it.pose().quaternion=DeckKeys.orientation(i).pico()
    }
    private val front=ModelEntity(mesh,paper).also{
        if(i>=8)it.pose().scaleVector=Vector3(.776f,.87f,1f)
        key.addChild(it)
    }
    private val labels=mutableMapOf<String,TextureResource>()
    private var current=""
    private var last=-1
    private fun stamp(text:String):TextureResource {
        val b=Bitmap.createBitmap(256,128,Bitmap.Config.ARGB_8888)
        val c=Canvas(b);val ink=Paint(Paint.ANTI_ALIAS_FLAG)
        ink.color=0xff562a24.toInt();c.drawRoundRect(5f,10f,251f,126f,52f,52f,ink)
        ink.shader=LinearGradient(0f,0f,0f,114f,0xfffff1c2.toInt(),0xffd48b38.toInt(),Shader.TileMode.CLAMP)
        c.drawRoundRect(5f,3f,251f,115f,51f,51f,ink)
        ink.shader=null
        ink.color=when(i){0,3,6->0xff0a5857.toInt();2,5,7->0xff923843.toInt();else->0xff183d5a.toInt()}
        c.drawRoundRect(14f,11f,242f,106f,44f,44f,ink)
        ink.color=0xffffedbe.toInt();ink.textSize=if(text.length==3)52f else 59f
        ink.typeface=Typeface.DEFAULT_BOLD;ink.textAlign=Paint.Align.CENTER
        c.drawText(text,128f,57f-(ink.ascent()+ink.descent())*.5f,ink)
        return TextureResource.create(b).apply{toGlobal()}
    }
    fun sync(p:Post,depth:Double){
        val visible=DeckKeys.enabled(i,p)
        if(visible!=key.selfEnabled)key.enabled=visible
        if(!visible)return
        val label=when{
            i==0&&p.mail.active->"回信"
            i==1&&p.phase==Phase.TREE&&p.atRest->"续玩"
            i==1&&p.canResume->"接着送"
            i==4&&p.mail.active->if(p.mail.step==SnowMail.Step.SENT)"下一封" else "再听"
            i==5&&p.mail.active->"收起"
            i==5&&p.mail.selected>=0 ->if(p.lit[p.mail.selected])"重听" else "送这家"
            i==5&&p.mail.studio.picture>0->"合影"
            else->DeckKeys.words[i]
        }
        if(current!=label){paper.setBaseColorTexture(labels.getOrPut(label){stamp(label)});current=label}
        val d=(depth*16).roundToInt()
        if(last!=d){front.pose().position=Vector3(0f,0f,-.00046f*d);last=d}
    }
    fun close(){labels.values.forEach{runCatching{it.close()}};paper.close();mesh.close()}
}
