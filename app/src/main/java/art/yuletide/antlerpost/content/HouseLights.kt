package art.yuletide.antlerpost.content

import art.yuletide.antlerpost.play.*
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import kotlin.math.*

/** The spatial scene has baked vertex colour. Tint a handful of shared
 * materials instead of rebuilding geometry, lights, or textures per frame. */
internal class HouseLights {
    private val paint=enamel()
    private val snow=enamel()
    private val hills=enamel()
    private val sky=enamel()
    private val houses=enamel()
    private val lamps=Mist(false)
    private val ribbon=Mist(false)
    private val glow=Mist(false)
    private val fog=Mist(false)
    private val shade=Mist(true)
    private val grouped=arrayOf(snow,hills,sky,houses,lamps.material,ribbon.material,glow.material,fog.material)
    private val last=IntArray(grouped.size){-1}

    fun material(toy:Toy):UnlitMaterial {
        val n=toy.shape
        return when {
            n=="softShade"->shade.material
            n=="auraCurtain"->ribbon.material
            n=="auraFog"->fog.material
            n=="aura" || n=="auraHomes" || n=="auraCoach" || n.startsWith("glare")->lamps.material
            isHalo(n)->glow.material
            n=="envSky" || n=="envStars"->sky
            n.startsWith("envLand") || n=="envPond" || n=="envBerms" || n=="envBank" || n=="envFrost"->snow
            n.startsWith("env") && !toy.aboard->hills
            n.startsWith("house") || n.startsWith("windows") || n.startsWith("lightsOverHill")->houses
            else->paint
        }
    }
    private fun tint(i:Int,r:Double,g:Double=r,b:Double=r){
        fun q(x:Double)=(x.coerceIn(.0,1.2)*208).roundToInt()
        val rgb=q(r)*65536+q(g)*256+q(b)
        if(last[i]==rgb)return
        last[i]=rgb
        grouped[i].setBaseColor(Color4(r.toFloat(),g.toFloat(),b.toFloat(),1f))
    }
    fun sync(s:LightScore){
        // The RGB bake already contains the warm snow bounce. Leave it
        // untouched. Bring in a little coloured light only during a finale.
        val h=s.hearth
        val a=s.aurora
        val t=s.train
        tint(0,1.0+.094*h+.042*t,1.0+.121*a+.055*h+.01*t,1.0+.113*a)
        tint(1,1.0+.068*h+.018*t,1.0+.04*a+.012*h,1.0+.044*a+.032*t)
        tint(2,1.0+.101*h+.041*t,1.0+.058*a,1.0+.038*a+.066*t)
        tint(3,1.0+.069*h,1.0+.014*h+.033*a,1.0+.046*a)
        tint(4,s.lamps)
        tint(5,s.curtain*(1-.068*a),s.curtain,s.curtain)
        tint(6,s.music)
        tint(7,s.haze)
    }
    fun close(){
        listOf(paint,snow,hills,sky,houses).forEach { runCatching{it.close()} }
        listOf(lamps,ribbon,glow,fog,shade).forEach {it.close()}
    }
}
