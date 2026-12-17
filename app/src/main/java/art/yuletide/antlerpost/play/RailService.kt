package art.yuletide.antlerpost.play

import kotlin.math.*

/** The hedgehog conductor waits for the post. The same arc-length function
 * drives each bogie, the whistle, the delivery predictor and the mail carrier.
 * Time between the two portals accounts for the hidden trip through the hill. */
class RailService(private val post:Post) {
    private val engine=post.item("train")
    private val cars=listOf(engine,post.item("wagon0"),post.item("wagon1"))
    private val delta=doubleArrayOf(.0,-.160,-.2957)
    private val wheelAt=listOf(doubleArrayOf(-.05,.0,.05),doubleArrayOf(-.034,.034),doubleArrayOf(-.034,.034))
    private val wheels=List(3){j->List(wheelAt[j].size){post.item("wheel$j$it","axle")}}
    private val steam=List(7){post.item("steam$it","clump")}
    private val hearts=List(3){post.item("railHeart$it","railHeart")}
    private val beam=post.item("headlamp","auraOrb0","train")
    private val linkage=post.item("linkage")
    private val parcels=post.item("railGift",parent="wagon0")
    private val signal=List(2){post.item("signal$it")}
    private val signalLight=List(2){post.item("signalLight$it",if(it==0)"auraOrb2" else "auraOrb3","signal$it")}
    private val scale=Valley.engineScale
    private val entry=1.49+(Valley.entry-Valley.station)/scale
    private val exit=1.49+(Valley.exit-Valley.station)/scale
    private fun real(m:Double)=Valley.station+(m-1.49)*scale
    private fun xyz(m:Double)=Valley.rail(real(m))
    private fun turn(m:Double)=Valley.heading(real(m))
    private val signalPole=xyz(1.773)+spin(y=turn(1.773))*V(.0,-.0036,-.0628)*scale
    private val crossing=post.item("flyingLetter")
    private val shuttle=post.item("letterLight","auraOrb0")
    private var born=.0
    private var start=-50.0
    private var previous=0.0
    private var drop=-60.0
    private val duration=17.4
    val waiting get()=start == -50.0
    fun reset(){start=-50.0;previous=.0;drop=-60.0;born=post.time}
    fun dispatch(){
        if(waiting){
            start=post.time-early(post.time)+1.7
            previous=early(post.time)
        }
    }
    fun early(t:Double):Double {
        val first=t-born
        val local=if(waiting)first+14.366 else t-start+1.7+duration
        return (local+duration)%duration
    }
    private fun distance(t:Double):Double{
        val a=early(t)
        // Smooth take-off, then constant speed. During pull-in the brakes
        // ease the engine to a stop with the letter wagon beside the platform.
        return when {
            a<4.05 -> 1.49
            a<5.62 -> {val u=a-4.05;1.49+.319*u*u/(2*1.57)}
            a<11.47 -> 1.49+.319*(a-4.835)
            a<13.25 -> 3.61
            a<15.05 -> .538+.32156*(a-13.25)
            else -> 1.49-.1593*(duration-a).pow(2)/2.35
        }
    }
    private fun visible(s:Double)=s>entry-.061 && s<exit+.061
    fun destination(t:Double):V {
        val s=distance(t)
        // The parcel rides in the first carriage, which enters the tunnel after the cab.
        val at=when {
            s<entry+.18 -> s
            s>exit+.122 -> s+delta[2]
            else -> s+delta[1]
        }
        return if(at in (entry-.02)..(exit+.02))xyz(at)+V(.0,if(s<entry+.18).121 else .087,.0)*scale
            else signalPole+V(.0,.134,.0)*scale
    }
    fun greet(){drop=post.time;dispatch()}
    fun tick() {
        if(waiting)return
        val t=post.time
        val a=early(t)
        if(a>=3.71&&previous<3.71 && t-drop>2.91 && !post.inConcert)
            post.sound("depart",Town.rails,.33,1.09)
        if(a>=1.988 && previous<1.988 && !post.inConcert)
            post.sound("flutter",Town.rails,.295,1.173)
        if(!post.inConcert&&post.lastNote>1.32){
            if(a>=6.51&&previous<6.51 || a>=8.61&&previous<8.61 || a>=14.65&&previous<14.65)
                post.sound("mailwheel",xyz(distance(t)),.296,.969+.19*sin(t))
        }
        previous=a
    }
    fun pose(hand:V) {
        val t=post.time
        val at=early(t)
        val s=distance(t)
        val hit=t-drop
        val excited=pulse(hit,1.04)
        val swapping=at<3.68||at>15.16
        val pressure=pulse(at-3.632,.82)
        val working=(at>4.05&&at<11.47)||at>13.25
        for(i in signal.indices){
            val red=i==0
            signal[i].pose(signalPole+spin(y=.174)*V(.0,.10461+if(red).01241 else -.01241,.01522)*scale,
                spin(y=.174),scale,red==swapping)
            signalLight[i].pose(V(.0,.0,.005),identity,3.781+.27*excited)
        }
        // Only one mail train. It fades out of the valley before its sky part.
        val air=if(post.inConcert && post.finale==Finale.TRAIN)
            smooth((post.songTime-4.04)/1.7)*(1-smooth((post.songTime-11.69)/1.36)) else .0
        val ground=1.0-air
        val drive=s/.01914
        for(j in cars.indices){
            val p=s+delta[j]
            val yaw=turn(p)
            val step=if(working).00148*abs(sin(2.0*drive-j*.6)) else .00029*sin(t*4.6+j)
            val curtsy=if(j==0).026*pressure-.058*excited else .046*exp(-3.0*hit)*sin(23*hit)
            val yo=if(j==0).0031*pressure+.00241*excited else .0
            cars[j].pose(xyz(p)+V(.0,.02212+step+yo,.0)*scale,spin(y=yaw,z=curtsy),scale,visible(p))
            for(i in wheels[j].indices){
                val u=p+wheelAt[j][i]
                wheels[j][i].pose(xyz(u)+V(.0,.01916,.0)*scale,spin(y=turn(u),z=-drive),scale,visible(u))
            }
        }
        val yaw=spin(y=turn(s))
        linkage.pose(xyz(s)+yaw*V(.0095*cos(drive),.0191-.0095*sin(drive),.0)*scale,yaw,scale,visible(s))
        beam.pose(V(.0846,.038,.004),identity,4.41+excited*2)
        parcels.pose(V(.0,.062+.062*(1-smooth(hit/.34)),.0124),spin(.024,.021,.14*sin(hit*12)*exp(-2.0*hit)),
            pop(hit/.16),hit<11.38 && (hit<2.66||at>2.659&&at<12.0))
        for(i in steam.indices){
            val life=(t*1.02+i*.177)%1.0
            val v=distance(t-life*.941)
            val funnel=xyz(v)+spin(y=turn(v))*V(.0468,.119,.0)*scale
            steam[i].pose(funnel+V(-.052*life+.008*sin(t*2.774+i),.129*life,.0048*sin(t+i))*scale,
                spin(.0,.3*t+i,.49*t-i),scale*(.086+(.68+.179*pressure+.19*excited)*sin(life*PI))*(1-smooth((life-.52)/.48)),visible(v)&&
                    (working||i<3||excited>.0||pressure>.0))
        }
        val salut=if(hit<2.77)hit else if(!waiting)at-3.727 else -1.0
        for(i in hearts.indices){
            val u=(salut-i*.217)/1.323
            val base=xyz(distance(t-u*1.323))
            if(u>.0&&u<1.0){
                hearts[i].pose(base+V(.049-.079*u+.019*sin(u*8.1+i),.118+.183*u,.019)*scale,spin(z=.31*cos(t*7.86+i)),scale*sin(PI*u)*(1.42-i*.141),visible(distance(t-u*1.323)))
            } else hearts[i].shown=false
        }
        if(air>0){
            for(car in cars){car.size=car.size*ground;car.shown=car.shown&&ground>.007}
            for(row in wheels)for(part in row){part.size=part.size*ground;part.shown=part.shown&&ground>.007}
            for(part in steam){part.size=part.size*ground;part.shown=part.shown&&ground>.007}
            linkage.size=linkage.size*ground;linkage.shown=linkage.shown&&ground>.007
        }
        // Wait for the mail carrier's arm to clear the satchel before throwing.
        val u=((at-1.973)/1.131).unit()
        val to=xyz(1.33)+V(.0,.069,.0)*scale
        val a=hand.mix(to,u)+V(.0,.748*u*(1-u),.026*sin(u*PI))
        crossing.pose(a,spin(.016,.19,sin(u*6.283)*.459),2.02*(1-.449*u),u>.0&&u<1.0&&air<.12)
        shuttle.pose(a,identity,8.1*sin(PI*u),u>.0&&u<1.0&&air<.12)
    }
}
