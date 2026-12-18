package art.yuletide.antlerpost.play

import kotlin.math.*

/** Two sky scenes grown from the received instruments. No camera travel,
 * no film or screen-space cutaway. The delivery order colours each spoke. */
internal class SnowConcert(private val p:Post) {
    private val flowers=List(8){p.item("feather$it","auraFeather"+it%2)}
    private val lights=List(8){p.item("edgeChime$it","auraThread$it")}
    private val halo=p.item("moonTrail","auraOrbit")
    private val ice=p.item("moonCrystal","snowDuet")
    private val glint=p.item("moonGlow","auraSnowDuet","moonCrystal")
    private val rails=p.item("skyTrack","auraExpress")
    private val cars=List(3){p.item("nightMail$it",if(it==0)"train" else "wagon"+(it-1))}
    private val wheelOffsets=listOf(doubleArrayOf(-.05,.0,.05),doubleArrayOf(-.034,.034),doubleArrayOf(-.034,.034))
    private val wheels=List(3){j->List(wheelOffsets[j].size){p.item("nightAxle$j$it","axle")}}
    private val embers=List(3){j->List(wheelOffsets[j].size){p.item("nightGlow$j$it","auraPulseWheel")}}
    private val offsets=doubleArrayOf(.0,-.16,-.2957)
    private val chimney=List(6){p.item("whistle$it",if(it%2==0)"clump" else "quaver"+(it+1))}
    private val beacon=p.item("moonLamp","auraOrb0","nightMail0")
    private val spark=p.item("moonLampB","winterCrown","nightMail0")
    private val radiance=p.item("moonLampC","auraCoronet","moonLampB")
    private val snowfall=p.item("fallingStars","auraGlitter")
    private val all=flowers+lights+listOf(halo,ice,glint,rails,beacon,spark,radiance,snowfall)+cars+wheels.flatten()+embers.flatten()+chimney
    private var visible=true
    private fun hide(){
        if(!visible)return
        all.forEach{it.shown=false}
        visible=false
    }
    fun paint(){
        val t=p.songTime-Town.cueAt(4)
        if(!p.inConcert || p.finale==Finale.HEARTH || t<0){hide();return}
        val fade=1-smooth((p.songTime-11.53)/1.463)
        visible=true
        if(p.finale==Finale.AURORA)aurora(t-Town.TICK,fade) else express(t,fade)
    }
    private fun aurora(t:Double,fade:Double){
        if(t<0){hide();return}
        val d=1.857
        val level=p.skyScore
        // Leave a small clear interval between the right petals and the
        // crescent at azimuth +.217. They used to share a bright outline.
        val here=p.ride.origin+V(-.119,.434+.014*sin(t*1.67)+.055*p.choir.skyRoom,-1.0)*d
        val rise=smooth(t/.72)
        val turn=.139*t+.074*sin(3.3*t)
        val radius=.277*d*fade*rise
        // The low register opens the halo. Every window bends its own feather.
        for(j in p.order.indices){
            val i=p.order[j]
            val a=turn-PI*.25*j
            val f=level.level[i]
            val on=pop((t-.147*j)/.839)
            val size=radius*on*(.837+.156*f+.081*cos(t*3.7-j*.78))
            val q=spin(.12*sin(t*.83+j*1.3),.237*cos(t*1.19+j*.758),a)
            flowers[j].pose3(here,q,V(max(.001,size*(.85+.34*f)),max(.001,size),max(.001,size)),size>.001)
            val k=smooth((t-.147*j)/.836)
            val target=here+q*V(.0,size,.0)
            val pos=(Town.mouths[i]+V(.0,.106)).mix(target,k)
            lights[i].pose(pos,spin(z=a),d*(2.21+2.45*f)*on*fade)
        }
        halo.pose(here+V(.0,.0,-.089),spin(.0,.132*cos(t*.961),-.204*t),radius*(.86+.19*level.low))
        val last=pop((p.songTime-Town.cueAt(7)+.261)/.676)
        val breath=.091*level.shimmer+.059*level.energy
        ice.pose(here+V(.0,.0,.123),spin(.142*cos(.87*t),.218*sin(t*1.62),.33*t),d*(.543+.681*last+breath)*pop(t/.448)*fade)
        glint.pose(Z,spin(z=-.62*t),.888+.312*level.shimmer)
        snowfall.pose(here+V(.0,-.223*t,-.164),spin(y=.231*t),d*.619*last*fade)
    }
    // Same curve as the mesh generator. Short tangent variations let each axle
    // follow the arch. The cylinder angle is integrated over the travelled arc.
    private val span=1.967
    private val scale=1.248*span
    private fun track(x:Double)=p.ride.origin+V(x,.407+.075*cos(3.55*x),-1+.089*cos(2.26*x))*span
    private fun tangent(x:Double)=spin(y=atan(.20114*sin(2.26*x)),z=atan(-.26625*sin(3.55*x)))
    private fun back(x:Double,metres:Double):Double {
        val mid=x-.5*metres/span
        val a=.20114*sin(2.26*mid);val b=.26625*sin(3.55*mid)
        return x-metres/(span*sqrt(1+a*a+b*b))
    }
    private fun distance(x:Double):Double = span*(1.0273*x-.00499*sin(7.10*x)-.00448*sin(4.52*x))
    private fun position(t:Double)=-1.45+.438*t+.007*sin(2*PI*t/Town.TICK)
    private fun express(t:Double,fade:Double){
        val level=p.skyScore
        val u=position(t)
        val begin=pop(t/.682)
        val shift=(1-smooth(t/.64))*.528+(1-fade)*.577-.039
        rails.pose(p.ride.origin+V(.0,shift*span,.0),identity,span,fade>.04)
        val world=V(.0,shift*span,.0)
        for(j in cars.indices){
            val x=back(u,-offsets[j]*scale)
            val q=tangent(x)
            val push=.00211*abs(sin(PI*t/Town.TICK-j*.73))+.00159*level.low
            val present=x in -1.58..1.52 && fade>.036
            cars[j].pose(track(x)+world+q*V(.0,.022+push,.0)*scale,q,scale,present)
            for(k in wheels[j].indices){
                val w=back(x,-wheelOffsets[j][k]*scale)
                val point=track(w)+world+V(.0,.01916*scale,.0)
                val spin=tangent(w)*spin(z=-distance(w)/(.01914*scale))
                wheels[j][k].pose(point,spin,scale,present)
                embers[j][k].pose(point+tangent(w)*V(.0,.0,.047)*scale,spin,scale*(.0169+.0028*level.low),present)
            }
        }
        val tip=V(.094,.058,.0)
        beacon.pose(tip,identity,5.373+2.707*level.energy)
        spark.pose(tip+V(.011,.018,.048),spin(z=.373*t),.197+.043*level.shimmer)
        radiance.pose(Z,identity,1.439)
        for(j in chimney.indices){
            val a=(t*1.012+j/6.0)%1.0
            val x=position(t-a/1.012)
            val q=track(x)+tangent(x)*V(.0468,.119,.0)*scale+world
            val arm=V(-.044*a+.009*sin(7.23*t+j),.109*a,.058*a)*scale
            val b=if(j%2==0).574 else .99
            chimney[j].pose(q+arm,spin(y=.267*cos(t*2+j),z=.397*cos(t*3.09+j)),scale*b*sin(PI*a)*begin*fade,x in -1.56..1.54)
        }
        for(j in p.order.indices){
            val i=p.order[j]
            val lift=level.level[i]
            val x=back(u,(.39+.046*j)*scale)
            lights[i].pose(track(x)+world+V(.0,.062+.035*cos(t*4.2+j)+.122*lift,.0),identity,span*(.972+2.61*lift)*begin*fade,x in -1.72..1.69)
        }
        snowfall.pose(p.ride.origin+V(.0,.41-.144*t,-1.47)*span,spin(y=-t*.248),span*.706*smooth((t-3.877)/.8)*fade)
    }
}
