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
    private val parcels=List(2){post.item("bagLetter$it","tinyLetter","mailBag")}
    private val watch=post.item("depotWatch","bauble2","postie")
    private val bunnyArm=post.item("bridgeArm","winterSleeve","hare")
    private val mitten=post.item("bridgeMitten","bauble0","hare")
    private val charm=post.item("threadEnd","starlit","fox")
    private val thread=List(5){post.item("wool$it","filament")}
    private val feather=post.item("airMail","tinyLetter","robin0")
    private val featherShine=post.item("airSeal","starlit","airMail")
    private val guiding=post.item("northLight","litSeed")
    private val guidingHalo=post.item("northHalo","auraOrb0")
    private val dew=List(3){post.item("warmMote$it","glintAmber")}
    private val tiny=List(3){post.item("warmSpeck$it","auraOrb0")}
    private val marks=listOf("hare","fox","fawn","cubby","robin0").mapIndexed{i,parent->
        post.item("winterMedal$i","laceStar",parent)
    }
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
    private fun alley(t:Double)=.45+.419*sin(.517*t-.646)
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
        val checks=pulse(f-1.145,1.279)*if(rail.waiting).0 else 1.0
        for(j in 0..1){
            parcels[j].pose(V(-.004+j*.01,.029+.005*j+.005*abs(cadence)*run+.023*checks,.0),
                spin(.14,.18,.196-.433*j-.21*checks),.725)
        }
        watch.pose(V(-.03-.026*checks,.064+.05*checks,.042),spin(-.32,.137,.123-.83*checks),.88*checks)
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
        val seconds=(t+2.541)%11.22
        val rest=if(seconds>9.91||seconds<.56)(seconds+1.31)%11.22 else seconds-4.587
        val stop=pulse(rest,1.438)
        val stamp=SnowSteps.beat(0,rest-.144)
        val jump=bounce(t)*(.006+.026*pulse(u,1.0))+.008*stamp
        val sidelong=(bridge(t+.077)-bridge(t-.077))/.046
        val bounce=.102*dance+.043*pulse(hit-1.326,.463)+.024*stop
        val mailUp=stop*(1-dance)
        mitten.pose(V(.034+.018*mailUp,.036+.039*mailUp+.016*stamp,.034),spin(-.32,.25,.37+.366*stamp),.851)
        val shoulder=V(.029,.042,.021)
        val forearm=mitten.p-shoulder
        bunnyArm.pose3(shoulder+forearm*.483,alongX(forearm),V(100*forearm.length(),1.013,1.0),mailUp>.016)
        marks[0].pose(V(.026,.056,.043),spin(z=.235),1.009,post.mail.garland.sings(0))
        rabbit.pose(p+V(.0,jump+bounce,.0),spin(.191*cos(t*5.817)*.497-.131*dance,1.196*sidelong+.135*sin(2.63*t)+2*PI*smooth((hit-.167)/1.057),-.189*sidelong+.134*sin(t*5.821)),.998-.17*listen)
        snout.pose(V(.0,.092,.01),spin(-.091+.085*sin(4.13*t)-.449*dance+.313*mailUp-.218*stamp,-.341*sidelong+.29*sin(t*1.498)+.251*mailUp,.064*cos(t*6.331)+.225*listen))
        for(j in 0..1){
            val d=j*2-1
            val nod=SnowSteps.beat(0,rest-.144,j)
            ears[j].pose(V(d*.018,.029,-.006),spin(-.167-.253*sin(t*5.813+j*.255)-.541*listen+.551*nod,
                -.233*nod,-d*(.276+.161*sin(t*3.142)+1.164*listen+.31*dance+.691*nod)))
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
        val play=(1-smooth(abs(travel)/.687))*(1-wag)
        val paw=SnowSteps.beat(1,(t+3.981)%4.406,duration=.319)*play
        val gait=sin(t*10.513)*abs(travel)
        val a=.233*sin(t*1.49)+1.165*travel+2*PI*smooth((hit-.286)/1.196)
        fox.pose(p+V(.0,.007*abs(gait)+.05*airborne-.007*play,.0),
            spin(x=.097*gait-.214*airborne+.118*play,y=a,z=-.092*travel+.112*wag+.163*paw))
        head.pose(V(.0,.093,.027),spin(-.118+.121*cos(t*2.713)-.613*pinch+.311*pulse(hit-.636,.811)+.475*play-.319*paw,.169*sin(t*1.87)-.237*travel,.122*cos(t*1.89)+.442*pinch))
        tail.pose(V(.0,.046,-.049),spin(.017-.187*cos(t*5.316)-.593*wag,.524*sin(t*3.592)+.517*wag*sin(t*12)+.264*travel+.351*paw,-.133*sin(t*3.481)))
        for(i in paws.indices){
            val d=if(i%2==0)1 else -1
            val f=if(i<2)1 else -1
            val reach=if(i==1)paw else .0
            paws[i].pose(V(d*.019,.0326+.008*reach,.026*f-.01+.017*reach),spin(-.711*gait*d*f-.669*airborne*f-1.144*reach,.055*d,.131*d))
        }
        val v=Valley.walk(2,path(t+.511))
        val near=fox.p+fox.rot*V(-.029,.022,.083+.023*paw)
        val ball=(v+V(.019*travel,.023+.166*airborne+.043*pulse(hit-.766,.47),.065)).mix(near,play)
        yarn.pose(ball+V(.0,.022*paw,.0),spin(y=.823*travel,z=-rate*5.8-PI*airborne-.825*paw))
        val knot=V(-.023,.062,.043)
        marks[1].pose(V(.018,.064,.053),spin(z=.186),.964,post.mail.garland.sings(1))
        charm.pose(knot,identity,.628+.141*paw)
        val start=fox.p+fox.rot*knot
        var a0=start
        for(j in thread.indices){
            val w=(j+1.0)/thread.size
            val target=start.mix(yarn.p,w)+V(.009*sin(2*PI*w),-.016*sin(PI*w),.012*sin(PI*w))
            val delta=target-a0
            thread[j].pose3((a0+target)*.5,alongX(delta),V(delta.length()*103,.746,.746),airborne<.047&&wag<.024)
            a0=target
        }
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
        val soon=t%(PI*2/.636)-1.941
        val eat=.69*pulse(soon,2.641)
        val beat=SnowSteps.beat(2,soon-.274,duration=.243)
        stag.pose(p+V(.0,.111+.007*abs(step)+.096*lift,.0),spin(.019*sin(t*3.37),yaw,-.292*dir+.22*lift),1.073)
        stagFace.pose(V(.078,.087-.029*eat+.005*sin(t*2.53),.009),spin(.113+eat-.47*lift-.167*beat,1.015+.216*cos(t*1.594),.173*step))
        jingle.pose(V(.079,.036,.034),spin(z=.522*step+.883*lift+.651*beat))
        redDot.pose(V(.0,-.006,.082),identity,2.91+3.41*lift+2.861*beat)
        marks[2].pose(V(.088,.059,.034),spin(y=.791),1.237,post.mail.garland.sings(2))
        val sniff=stag.p+stag.rot*(stagFace.p+stagFace.rot*V(.0,-.009,.122))*1.073
        val sky=pop((soon-.097)/.568)*(1-smooth((soon-2.147)/.861))
        val sprout=max(lift,sky)
        val arc=if(sky>.0)smooth((soon-1.174)/1.183) else .0
        val shift=V(-.053*arc,.202*arc*arc+.042*beat+.09*lift*(1-arc),.0)
        guiding.pose(sniff+shift,spin(z=.429*sin(t*4.013)+.714*beat),(.894+.189*beat)*sprout)
        guidingHalo.pose(sniff+shift,identity,(5.86+.814*beat)*sprout)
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
        // Stop at the street end where the tall green roof no longer
        // occludes the bear's lantern. Three fireflies gather there.
        val pause=(.517*t+1.985)%(2*PI)
        val hush=pulse(pause-.278,1.993)
        val beckon=SnowSteps.beat(3,(pause-.853)/.517,duration=.357)
        val walk=sin(a*25.78)*abs(cos(.517*t-.646))
        val turn=.677*tanh(3.792*cos(.517*t-.646))
        cub.pose(q+V(.0,.0034+.008*abs(walk)+.011*cheer,.0),spin(.074+.388*bow,turn-.24+.481*hush,.121*walk+.156*cheer*sin(13*t)),1.032)
        bearHead.pose(V(.0,.154,.0),spin(-.138-.061*walk-.29*cheer+.385*hush-.154*beckon,-.28*turn+.315*sin(.963*t)+.268*hush,.219*cos(t*1.52)+.43*cheer-.161*hush))
        lamp.pose(V(.057,.057+.051*cheer+.018*hush+.014*beckon,.039+.024*hush),spin(.089,.0,.361*cos(a*24)+1.141*cheer+.473*beckon))
        shine.pose(V(.0,-.043,.0),identity,5.929+5.837*cheer+4.516*beckon)
        marks[3].pose(V(-.031,.097,.049),spin(.0,-.29,.124),1.343,post.mail.garland.sings(3))
        val flame=cub.p+cub.rot*(lamp.p+lamp.rot*V(.0,-.041,.0))*1.032
        for(j in dew.indices){
            val f=t*3.663+j*2.091
            val near=V(.026+.058*sin(f),.086+.051*cos(f),.023+.027*cos(t*2+j))
            val orb=flame+near*(.79+.271*beckon)
            val lit=(.841+.181*sin(t*8.616+j))*max(hush,cheer)
            dew[j].pose(orb,spin(z=f),.521*lit)
            tiny[j].pose(orb,identity,2.47*lit)
        }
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
            val resting=1-pace
            val signal=SnowSteps.beat(4,(k+5.059)%(PI/.387)-.03,duration=.229)*resting
            if(i==0){
                val sway=sin(k*7.76)*pace
                feather.pose(V(.0,-.0025-.003*signal,.0541),spin(.296+.581*sway,-.178*sway,.225*echo+.192*sin(k*4.33)),1.24)
                featherShine.pose(V(.0,-.002,.0047),spin(z=.169*t),.514+.35*signal)
                marks[4].pose(V(.0,.001,.032),spin(z=-.174),.821,post.mail.garland.sings(4))
            }
            val scale=if(i==0)1.077 else .814-i*.053
            birds[i].pose(a,spin(.093*sin(5.16*t)+.31*signal,1.269*tanh(cos(f)*4.8)*(1-.726*resting)+.196*sin(2.237*k),
                -.173*sin(7.241*k)+.751*echo+.181*signal),scale)
            for(j in 0..1){
                val s=j*2-1
                val flap=sin(k*24.273)
                wings[2*i+j].pose(V(.016*s,.008,-.01),spin(y=if(s>0).0 else PI,z=(.97*flap+.344)*pace-.791*(1-pace)+.711*signal))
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
