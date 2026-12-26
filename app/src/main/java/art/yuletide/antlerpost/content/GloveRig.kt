package art.yuletide.antlerpost.content

import art.yuletide.antlerpost.play.*
import kotlin.math.*

/** Points use the same metre space as the sleigh. The hint has no collider.
 * Only the individual, visible enamel keys have touch and ray surfaces. */
internal object DeckKeys {
    val names=listOf("visitOffice","mailbox","collection","postDoor","paperStack","officeAction","rearLeft","rearRight")+List(6){"rhyme$it"}
    val words=listOf("邮局","选屋","收藏","回雪镇","来信","相机","左铃","右铃")+WinterPost.animals
    val centers=listOf(V(-.136,-.295,-.357),V(.0,-.306,-.359),V(.136,-.295,-.357),
        V(.143,-.23,.381),V(.0,-.23,.381),V(-.143,-.23,.381),V(.141,-.14,.396),V(-.141,-.14,.396))+List(6){V((2.5-it)*.062,-.149,.397)}
    val tilt=spin(x=-.665)
    fun orientation(i:Int)=if(i<3)tilt else spin(x=-.48,y=PI)
    fun bell(i:Int)=i in 6..7
    fun enabled(i:Int,p:Post)=when{
        i<6->true
        bell(i)->p.mail.active&&!p.mail.front&&p.mail.step!=SnowMail.Step.SENT
        else->p.atRest&&!p.mail.studio.waiting&&!p.mail.garland.performing
    }
    fun extent(i:Int)=if(i>=8)V(.056,.04,.038) else V(.074,.044,.044)
    fun closest(v:V,margin:Double=.0,post:Post?=null):Int{
        for(i in centers.indices){
        val p=centers[i]
        if((v.z<.0)!=(p.z<.0)||post!=null&&!enabled(i,post))continue
        val q=(if(p.z<0) spin(x=.665) else spin(x=.48)*spin(y=-PI))*(v-p)
        val extent=extent(i)
        if(abs(q.x)<extent.x*.5+margin&&abs(q.y)<extent.y*.5+margin&&abs(q.z)<extent.z*.5+margin)return i
        }
        return -1
    }
}

/** One shared palm, cuff, three flexible segments per digit. No tracking
 * transforms are serialized or sent to the sound engine. The fingertip
 * markers survive partial tracking but an absent hand leaves no ghost. */
internal class GloveRig(private val post:Post,private val side:Int){
    private val parts=ArrayList<Toy>(20)
    private fun piece(id:String,asset:String)=post.item("fingerGlove$side$id",asset).also{it.shown=false;parts.add(it)}
    private val palm=piece("Palm","winterPalm$side")
    private val cuff=piece("Cuff","winterCuff$side")
    private val yarn=List(15){piece("Digit$it",(if(it==2||it==5)"winterTip" else "winterYarn")+side)}
    private val tips=List(2){piece("Light$it","winterGlow")}
    private val snap=piece("Snap","auraTouch")
    private var hadGrip=false
    private var click=-1.0
    fun hide(){
        for(t in parts)t.shown=false
        hadGrip=false;click=-1.0
    }
    fun paint(f:Fingers?,close:Boolean,grip:Boolean,now:Double) {
        if(f==null||!f.usable){hide();return}
        if(!hadGrip&&grip)click=now
        hadGrip=grip
        val age=now-click
        val joints=f.pose
        val palmOk=joints!=null&&joints.size==21&&joints[0]!=null&&joints[5]!=null&&joints[9]!=null&&joints[17]!=null
        var usablePalm=false
        if(palmOk){
            val wrist=joints!![0]!!
            val ray=joints[9]!!-wrist
            val width=joints[5]!!-joints[17]!!
            val len=ray.length()
            val w=width.length()
            if(len in .042.. .147 && w in .029.. .11 && wrist.sane()){
                val turn=alongX(ray)*(if(ray.x<0)spin(z=PI) else identity)
                val cross=Spin(-turn.x,-turn.y,-turn.z,turn.w)*width
                val roll=turn*spin(x=atan2(cross.z,cross.y))
                val across=(w+.026).coerceIn(.064,.105)
                palm.pose3(wrist+ray*.518,roll,V(len*1.095,across,.039))
                cuff.pose3(wrist-ray*.052,roll,V(.044,across*.865,.052))
                usablePalm=true
            }
        }
        if(!usablePalm){palm.shown=false;cuff.shown=false}
        for(i in yarn.indices){
            val n=1+4*(i/3)+i%3
            val a=joints?.getOrNull(n)
            val b=joints?.getOrNull(n+1)
            val digit=yarn[i]
            if(a==null||b==null||!usablePalm){digit.shown=false;continue}
            val d=b-a
            val len=d.length()
            if(len !in .005.. .085){digit.shown=false;continue}
            val diameter=(when(i/3){0->.025;4->.018;else->.021})-.001*(i%3)
            digit.pose3((a+b)*.5,alongX(d),V(len+.68*diameter,diameter,diameter))
        }
        // Small gold thimbles stay outside the parcel even at full pinch.
        for(i in 0..1){
            val at=if(i==0)f.index else f.thumb
            tips[i].pose(at,identity,when{grip->.020;close->.017;else->.012},close||grip||!usablePalm||!yarn[if(i==0)5 else 2].shown)
        }
        snap.pose(f.middle,spin(x=-.24,z=age*2),.68*pulse(age,.205),grip&&age<.205)
    }
}
