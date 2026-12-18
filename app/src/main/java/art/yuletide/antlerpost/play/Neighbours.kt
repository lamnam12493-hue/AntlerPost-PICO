package art.yuletide.antlerpost.play

import kotlin.math.*

/** The three moving delivery targets use the same motion functions for
 * intercepts and animation, including the curved deck of the bridge. */
class Neighbours(private val post:Post,private val rail:RailService) {
    private val feet=List(5){post.item("shade$it","softShade")}
    private val mail=post.item("postie")
    private val bag=post.item("mailBag",parent="postie")
    private val cap=post.item("mailCap",parent="postie")
    private val boots=List(2){post.item("mailBoot$it","mailBoot","postie")}
    private val sleeves=List(2){post.item("mailSleeve$it","mailSleeve","postie")}
    private val rabbit=post.item("hare")
    private val snout=post.item("hareHead",parent="hare")
    private val ears=List(2){post.item("hareEar$it","hareEar","hareHead")}
    private val valentines=List(4){post.item("hareScrap$it","hareScrap")}
    private val fox=post.item("fox")
    private val head=post.item("foxHead",parent="fox")
    private val tail=post.item("foxTail",parent="fox")
    private val paws=List(4){post.item("foxPaw$it","foxPaw","fox")}
    private val yarn=post.item("redBall")
    private val prints=List(10){post.item("pawPrint$it","footprint")}
    private val cub=post.item("cubby")
    private val bearHead=post.item("cubHead",parent="cubby")
    private val bearPaws=List(2){post.item("cubBoot$it","cubBoot","cubby")}
    private val lamp=post.item("cubLamp",parent="cubby")
    private val shine=post.item("warmPaw","auraOrb0","cubLamp")
    private val stag=post.item("fawn","courser")
    private val stagFace=post.item("fawnHead","courserHead","fawn")
    private val jingle=post.item("fawnBell",parent="fawn")
    private val stagPaws=List(4){post.item("fawnLeg$it","upperLeg"+(it/2),"fawn")}
    private val stagAnkles=List(4){post.item("fawnHoof$it","lowerLeg","fawnLeg$it")}
    private val birds=List(3){post.item("robin$it","robin")}
    private val wings=List(6){post.item("robinWing$it","robinWing","robin"+(it/2))}
    private val redDot=post.item("fawnLight","auraOrb2","fawnHead")
    private val postOff=V(.0,.201,.0)
    private fun street(t:Double)=if(rail.waiting) .449+.433*sin(t*.859) else {
        val f=rail.early(t)
        smooth((f-4.892)/4.894)-smooth((f-10.995)/5.631)
    }
    private fun bridge(t:Double):Double{
        val a=(t+2.541)%11.22
        return smooth((a-.56)/4.053)-smooth((a-6.038)/4.163)
    }
    private fun bounce(t:Double)=abs(sin(5.813*t))*(.69+.31*sin(2.13*t))
    private fun path(t:Double)=.484+.419*sin(t*.713+.679)+.082*cos(t*1.49)
    private fun hillside(t:Double)=.477+.424*cos(.636*t+1.82)
    private fun alley(t:Double)=.50+.481*sin(.517*t-.646)
    private fun perch(t:Double):V{
        val a=t*.387
        val v=.5+.5*sin(a)
        val r=Town.evergreen+V(.081,.554,.231)
        val s=Town.clock+V(-.063,.844,.178)
        val fly=smooth((v-.094)/.814)
        return r.mix(s,fly)+V(.0,.131*sin(PI*fly)+.066*abs(sin(.941*t))+.021*sin(3.316*t),.317*sin(fly*PI))
    }
    var chosenBird=0
    private fun birdAt(i:Int,t:Double,echo:Double=.0):V{
        val k=t-i*.476
        return perch(k)+V(-i*.048,-i*.038+.051*abs(sin(2.46*k))+.181*echo,i*.073+i*.154*echo)
    }
    fun destination(i:Int,t:Double):V=when(i){
        Town.STAG->Valley.walk(3,hillside(t))+V(.0,.217,.044)
        Town.CUB->Valley.walk(4,alley(t))+V(.0,.163,.0)
        Town.BIRD->birdAt(chosenBird,t)
        Town.MAIL->Valley.walk(0,street(t))+postOff
        Town.HARE->Valley.walk(1,bridge(t))+V(.0,.112+.032*bounce(t),.0)
        else->Valley.walk(2,path(t))+V(.0,.099,.018)
    }
    private fun shadow(n:Int,p:V,size:Double,u:Double){
        val slope=Valley.walk(n,u,true)
        feet[n].pose3(p+V(.0,.0068,.0),spin(slope.x,.0,slope.z),V(size*100,1.0,size*80))
    }
    private fun step(t:Double):V{
        val f=rail.early(t)
        val u=street(t)
        val hit=post.after(Town.MAIL)
        val p=Valley.walk(0,u)
        val step=(street(t+.02)-street(t-.02))/.008
        val run=min(1.0,abs(step))
        val cadence=sin(39.614*u)
        val salute=pulse(hit-0.187,1.414)
        val take=pulse(f-1.44,1.174)*if(rail.waiting).0 else 1.0
        val send=pulse(f-3.34,1.59)*if(rail.waiting).0 else 1.0
        val bounce=pulse(hit,.548)
        val y=.0046*abs(cadence)*run+.0017*sin(t*4.01)+.028*bounce
        val look=(if(rail.waiting).12 else 2.89*smooth((f-4.568)/.91)*(1-smooth((f-10.321)/.99)))
        val yaw=.334*sin(u*4.26)+.113*sin(t*2.072)-.572*take+look
        mail.pose(p+V(.0,y,.0),spin(x=-.12+.081*sin(t*2.201)-.32*bounce,y=yaw*(1-salute)+.247*salute,z=.063*cadence-.157*salute),1.437)
        bag.pose(V(.037,.047,.012),spin(x=.17+cadence*.23*run,y=.154,z=sin(t*4.214)*.103))
        val tip=pulse(hit,.821)
        cap.pose(V(.023*sin(tip*PI),.138+.103*tip,.004),spin(-.088+.3*take,.124+tip*.494,-.176+tip*1.43+.22*salute))
        for(j in 0..1){
            val s=j*2-1
            val march=run*cadence*s
            boots[j].pose(V(s*.0157,.0314,.0),spin(-.607*march,.172*s,.032*s))
            val greeting=if(j==0)max(salute,send)*(2.531+.379*sin(t*15.343)) else 1.46*salute
            val toss=if(j==0)1.994*take else 0.0
            sleeves[j].pose(V(.0291*s,.079,.002),spin(.48*march-.14-.547*take,.172*s,s*(.358+greeting+toss+.153*sin(3*t))))
        }
        shadow(0,p,.106-.016*bounce,u)
        for(i in prints.indices){
            val w=if(step>0) u-.028*(i+1) else u+.028*(i+1)
            val q=Valley.walk(0,w)+V(if(i%2==0)-.016 else .016,.0043,.0)
            prints[i].pose(q,spin(y=.139),.891-.051*i,!rail.waiting&&w>.0&&w<1.0&&run>.18)
        }
        val a=sleeves[0]
        return mail.p+mail.rot*(a.p+a.rot*V(.0,-.041,.01))*1.437
    }
    private fun hop(t:Double){
        val u=bridge(t)
        val p=Valley.walk(1,u)
        val hit=post.after(Town.HARE)
        val listen=pulse(hit,.436)
        val dance=pulse(hit-.176,1.077)
        val jump=bounce(t)*(.006+.026*pulse(u,1.0))
        val sidelong=(bridge(t+.077)-bridge(t-.077))/.046
        val bounce=.102*dance+.043*pulse(hit-1.326,.463)
        rabbit.pose(p+V(.0,jump+bounce,.0),spin(.191*cos(t*5.817)*.497-.131*dance,1.196*sidelong+.135*sin(2.63*t)+2*PI*smooth((hit-.167)/1.057),-.189*sidelong+.134*sin(t*5.821)),.998-.17*listen)
        snout.pose(V(.0,.092,.01),spin(-.091+.085*sin(4.13*t)-.449*dance,-.341*sidelong+.29*sin(t*1.498),.064*cos(t*6.331)+.225*listen))
        for(j in 0..1){
            val d=j*2-1
            ears[j].pose(V(d*.018,.029,-.006),spin(-.167-.306*sin(t*5.813+j*.255)-.541*listen,.0,-d*(.276+.161*sin(t*3.142)+1.164*listen+.31*dance)))
        }
        shadow(1,p,.072-.021*dance,u)
        for(i in valentines.indices){
            val a=(hit-.233*i)/1.392
            if(a<=.0||a>=1.0){valentines[i].shown=false;continue}
            val q=p+V((if(i%2==0)-1 else 1)*(.044+.119*a)+.019*sin(a*6.283+i),.113+.233*a+.117*a*(1-a),.043+.051*a)
            valentines[i].pose(q,spin(z=.32*sin(i+8*a)),1.271*sin(PI*a))
        }
    }
    private fun trot(t:Double){
        val hit=post.after(Town.FOX)
        val pinch=pulse(hit,.61)
        val airborne=pulse(hit-.1,.731)
        val wag=pulse(hit-.16,1.951)
        val rate=path(t)
        val p=Valley.walk(2,rate)
        val travel=((path(t+.124)-path(t-.124))*13.0).coerceIn(-1.0,1.0)
        val gait=sin(t*10.513)*abs(travel)
        val a=.233*sin(t*1.49)+1.165*travel+2*PI*smooth((hit-.286)/1.196)
        fox.pose(p+V(.0,.007*abs(gait)+.05*airborne,.0),spin(x=.097*gait-.214*airborne,y=a,z=-.092*travel+.112*wag))
        head.pose(V(.0,.093,.027),spin(-.118+.121*cos(t*2.713)-.613*pinch+.311*pulse(hit-.636,.811),.169*sin(t*1.87)-.237*travel,.122*cos(t*1.89)+.442*pinch))
        tail.pose(V(.0,.046,-.049),spin(.017-.187*cos(t*5.316)-.593*wag,.524*sin(t*(if(wag>.0)12.0 else 3.592))+.264*travel,-.133*sin(t*3.481)))
        for(i in paws.indices){
            val d=if(i%2==0)1 else -1
            val f=if(i<2)1 else -1
            paws[i].pose(V(d*.019,.0326,.026*f-.01),spin(-.711*gait*d*f-.669*airborne*f,.055*d,.131*d))
        }
        val v=Valley.walk(2,path(t+.511))
        yarn.pose(v+V(.019*travel,.023+.166*airborne+.043*pulse(hit-.766,.47),.065),spin(y=.49*t,z=-rate*5.8-PI*airborne))
        shadow(2,p,.076-.019*airborne,rate)
    }
    private fun hillsideFriends(t:Double){
        val hit=post.after(Town.STAG)
        val lift=pulse(hit,.784)
        val u=hillside(t)
        val p=Valley.walk(3,u)
        val dir=-sin(.636*t+1.82)
        val velocity=abs(dir)
        val step=sin(u*PI*6.39)*velocity
        val look=1.07-.93*tanh(dir*4.2)
        val yaw=-1.173+.398*look+.097*sin(t*.889)
        val eat=.69*pulse((t+.41)%9.88-5.684,2.641)
        stag.pose(p+V(.0,.111+.007*abs(step)+.096*lift,.0),spin(.019*sin(t*3.37),yaw,-.292*dir+.22*lift),1.073)
        stagFace.pose(V(.078,.087-.029*eat+.005*sin(t*2.53),.009),spin(.113+eat-.47*lift,1.015+.216*cos(t*1.594),.173*step))
        jingle.pose(V(.079,.036,.034),spin(z=.522*step+.883*lift))
        redDot.pose(V(.0,-.006,.082),identity,2.91+3.41*lift)
        for(k in stagPaws.indices){
            val side=if(k%2==0)1 else -1
            val front=if(k<2)1 else -1
            val back=.291*step*side*front
            stagPaws[k].pose(V(.047*front,-.012,.022*side),spin(z=back+front*.43*lift))
            stagAnkles[k].pose(V(.0,-.043,.0),spin(z=.112*front-.29*back-.697*lift*front))
        }
        shadow(3,p,.131-.032*lift,u)
        val a=alley(t)
        val h=post.after(Town.CUB)
        val bow=pulse(h,.539)
        val cheer=pulse(h-.213,1.735)
        val q=Valley.walk(4,a)
        val walk=sin(a*25.78)*abs(cos(.517*t-.646))
        val turn=.677*tanh(3.792*cos(.517*t-.646))
        cub.pose(q+V(.0,.0034+.008*abs(walk)+.011*cheer,.0),spin(.074+.388*bow,turn-.24,.121*walk+.156*cheer*sin(13*t)),1.032)
        bearHead.pose(V(.0,.154,.0),spin(-.138-.061*walk-.29*cheer,-.28*turn+.315*sin(.963*t),.219*cos(t*1.52)+.43*cheer))
        lamp.pose(V(.057,.057+.051*cheer,.039),spin(.089,.0,.361*cos(a*24)+1.141*cheer))
        shine.pose(V(.0,-.043,.0),identity,5.929+5.837*cheer)
        for(i in 0..1){
            val s=i*2-1
            bearPaws[i].pose(V(.024*s,.038,.001),spin(.597*walk*s,.17*s,.031*s))
        }
        shadow(4,q,.101,a)
    }
    private fun flight(t:Double){
        val echo=pulse(post.after(Town.BIRD),1.769)
        for(i in birds.indices){
            val k=t-i*.476
            val f=.387*k
            val pace=min(1.0,abs(cos(f))*1.47)
            val a=birdAt(i,t,echo)
            val scale=if(i==0)1.077 else .814-i*.053
            birds[i].pose(a,spin(.093*sin(5.16*t),1.269*tanh(cos(f)*4.8)+.196*sin(2.237*k),-.173*sin(7.241*k)+.751*echo),scale)
            for(j in 0..1){
                val s=j*2-1
                val flap=sin(k*24.273)
                wings[2*i+j].pose(V(.016*s,.008,-.01),spin(y=if(s>0).0 else PI,z=(.97*flap+.344)*pace-.791*(1-pace)))
            }
        }
    }
    fun pose(){
        val t=post.time
        rail.pose(step(t))
        hop(t)
        trot(t)
        hillsideFriends(t)
        flight(t)
    }
}
