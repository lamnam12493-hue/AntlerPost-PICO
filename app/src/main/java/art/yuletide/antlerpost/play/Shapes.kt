package art.yuletide.antlerpost.play

import kotlin.math.*

/** Metres, Y up, -Z in front of a viewer. Compiled for the Spatial app and browser. */
data class V(val x:Double=0.0,val y:Double=0.0,val z:Double=0.0){
    operator fun plus(b:V)=V(x+b.x,y+b.y,z+b.z)
    operator fun minus(b:V)=V(x-b.x,y-b.y,z-b.z)
    operator fun times(b:Double)=V(x*b,y*b,z*b)
    fun length()=sqrt(x*x+y*y+z*z)
    fun mix(b:V,f:Double)=this+(b-this)*f
    fun sane()=x.isFinite()&&y.isFinite()&&z.isFinite()
}
val Z=V()
data class Spin(val x:Double=0.0,val y:Double=0.0,val z:Double=0.0,val w:Double=1.0){
    operator fun times(b:Spin)=Spin(
        w*b.x+x*b.w+y*b.z-z*b.y, w*b.y+y*b.w+z*b.x-x*b.z,
        w*b.z+z*b.w+x*b.y-y*b.x, w*b.w-x*b.x-y*b.y-z*b.z
    )
    operator fun times(p:V):V {
        val u=2*(y*p.z-z*p.y)
        val v=2*(z*p.x-x*p.z)
        val t=2*(x*p.y-y*p.x)
        return V(p.x+w*u+y*t-z*v,p.y+w*v+z*u-x*t,p.z+w*t+x*v-y*u)
    }
}
val identity=Spin()
fun spin(x:Double=0.0,y:Double=0.0,z:Double=0.0)=
    Spin(y=sin(.5*y),w=cos(.5*y))*Spin(x=sin(.5*x),w=cos(.5*x))*Spin(z=sin(.5*z),w=cos(.5*z))
fun alongX(d:V):Spin{
    val v=if(d.x<0.0)d*(-1.0) else d
    val w=v.length()+v.x
    val n=sqrt(w*w+v.y*v.y+v.z*v.z)
    return if(n<1e-8) identity else Spin(0.0,-v.z/n,v.y/n,w/n)
}
fun scale(t:Double)=V(t,t,t)
fun Double.unit()=coerceIn(0.0,1.0)
fun smooth(value:Double):Double { val u=value.unit();return u*u*(3-2*u) }
fun pop(t:Double):Double{val u=t.unit()-1;return 1+2.42*u*u*u+1.42*u*u}
fun pulse(t:Double,duration:Double)=sin(PI*(t/duration).unit())
data class Toy(val id:String,val shape:String,val parent:String="",var p:V=Z,
               var rot:Spin=identity,var size:V=scale(1.0),var shown:Boolean=true){
    // Assets in the valley are laid out to human scale. The launcher, the returned
    // gift and anything attached to them remain in hand reach. A moving present
    // crosses the two coordinate spaces continuously as it leaves the antlers.
    // The tracking origin, body of the postal sleigh and hand poses stay fixed.
    // One translation on the valley root gives real parallax at the glass/trees.
    private val handheld=id in setOf("deer","bandL","bandR","sled","reply","locator","parcel")||
        id.startsWith("tug")||id.startsWith("finger")||id.startsWith("musicLoop")||
        id=="railImpulse"||id.startsWith("railCradle")||id.startsWith("railGem")||id.startsWith("railFrost")||id.startsWith("railWing")||id.startsWith("reinLight")
    val aboard=parent.isEmpty()&&(handheld||id.startsWith("wish")||id.startsWith("trail")||id.startsWith("confetti")||id=="wave"||
        id.startsWith("vault")||id.startsWith("ledger")||id=="envDeck"||id=="envCabinet"||id=="envWorkbench"||id=="envCoach"||id=="auraCoach"||
        id=="cocoa"||id.startsWith("replyNote")||id=="envSky"||id=="envStars"||id=="auraCurtain")
    val magnification:Double get()=when {
        parent.isNotEmpty() -> 1.0
        handheld&&id!="parcel" -> 1.0
        id=="parcel"||id.startsWith("trail")||id.startsWith("confetti")||id=="wave" ->
            1+(Valley.MAG-1)*smooth((-p.z-.652)/.586)
        else -> Valley.MAG
    }
    fun pose(pos:V,angle:Spin=identity,factor:Double=1.0,visible:Boolean=true) {
        p=pos;rot=angle;size=scale(max(.0001,factor));shown=visible && factor>.0001
    }
    fun pose3(pos:V,angle:Spin,s:V,visible:Boolean=true){
        p=pos;rot=angle;size=s;shown=visible
    }
}
