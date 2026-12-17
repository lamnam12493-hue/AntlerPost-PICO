package art.yuletide.antlerpost.content

import art.yuletide.antlerpost.play.*
import com.pico.spatial.core.ecs.*
import com.pico.spatial.core.ecs.resource.*
import com.pico.spatial.core.math.*
import com.pico.spatial.tracking.hmd.HMDTrackingProvider
import kotlin.math.*

/** A small, world-locked prologue. The parcel and the sky reuse the actual
 * resources of the stage. Each star marks one eighth of the mesh upload. */
internal class Arrival(private val root:Entity, private val mesh:Map<String,MeshResource>) {
    private val frame=Entity().also { root.addChild(it) }
    private val paint=enamel()
    private val haze=Mist(false)
    private val board=Postmark(frame).also { it.opening() }
    private var placed=false
    private var retired=false
    private fun shape(key:String,owner:Entity=frame,mag:Double=1.0):ModelEntity {
        val obj=ModelEntity(mesh.getValue(key),if(isHalo(key))haze.material else paint)
        owner.addChild(obj)
        obj.pose().scaleVector=scale(mag).pico()
        return obj
    }
    private val dome=shape("envSky",mag=Valley.MAG)
    private val moon=shape("envStars",mag=Valley.MAG)
    private val curtain=shape("auraCurtain",mag=Valley.MAG)
    private val snow=shape("flakeField0",mag=Valley.MAG)
    private val hills=Entity().also { it.pose().position=Vector3(.0f,-7.32f,.0f);frame.addChild(it) }
    private val layers=HashSet<String>()
    private val box=shape("parcel",mag=1.49)
    private val lid=shape("parcelLid",box)
    private val glow=shape("auraPulse2",mag=2.13)
    private val stars=List(8){shape("glintAmber")}
    fun advance(head:HMDTrackingProvider,fraction:Double){
        if(!placed){
            val eye=head.latestData.hmdPose
            val valid=eye.position.y>.31f&&eye.position.y.isFinite()
            val dir=eye.rotation.rotateVector(Vector3(0f,0f,-1f))
            val yaw=if(valid)atan2(-dir.x,-dir.z) else 0f
            frame.pose().position=root.convertPositionFrom(if(valid)eye.position else Vector3(.0f,1.33f,.0f),null)
            frame.pose().quaternion=root.convertRotationFrom(Quat(Vector3(0f,1f,0f),yaw),null)
            placed=valid
        }
        if(layers.size<12){
            for(name in listOf("envRange0","envRange1","envRange2","envWood0","envWood1",
                "envLand0","envLand66","envLand132","envTown0","envRidge0","envGrove0","envGrove1")){
                if(mesh.containsKey(name)&&layers.add(name))shape(name,hills,Valley.MAG)
            }
        }
        val a=2*PI*fraction
        val centre=V(.0,.017+.009*sin(2*a),-1.04)
        box.pose().apply{
            position=centre.pico()
            quaternion=spin(x=.182+.056*sin(a),y=.42*cos(a-1.1),z=.055*sin(2*a)).pico()
        }
        lid.pose().position=V(.0,.0301+.0023*pulse(fraction,.61),.0).pico()
        glow.pose().position=(centre+V(.0,.019,-.083)).pico()
        snow.pose().position=V(.0,-1.62*fraction,.0).pico()
        curtain.pose().quaternion=spin(y=.047*sin(a)).pico()
        for((i,s) in stars.withIndex()){
            val k=i-3.5
            val d=fraction*8.03-i
            val size=.147+.516*smooth(d/.399)+.267*pulse(d,1.31)
            s.pose().apply{
                position=V(k*.047,-.219+.00174*k*k+.004*pulse(d,1.31),-1.046+.003*k*k).pico()
                scaleVector=scale(size).pico()
                quaternion=spin(z=.193*k+.8*pulse(d,1.38)).pico()
            }
        }
    }
    fun retire(){
        if(retired)return
        retired=true
        frame.enabled=false
    }
    fun close(){
        runCatching {retire()}
        board.close()
        haze.close()
        runCatching {paint.close()}
    }
}
