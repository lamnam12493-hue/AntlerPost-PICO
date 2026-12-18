package art.yuletide.antlerpost.play

import kotlin.math.abs

/** A phrase stores played envelopes and quantised spacing, never a recording.
 * The link is intentionally limited to these digits. Treat it as untrusted. */
internal data class BellSong(val voice:Int,val tune:String,val gaps:String){
    val code="$voice$tune$gaps"
    val sides=tune.map{side(it-'0')}.joinToString("")
    fun gap(i:Int)=if(i in gaps.indices)steps[gaps[i]-'0'] else .55
    fun key(i:Int)=tune[i]-'0'

    companion object {
        private val steps=doubleArrayOf(.20,.254,.3125,.375,.46875,.557,.625,.75)
        fun beat(seconds:Double):Char {
            val index=steps.indices.minBy {abs(seconds-steps[it])}
            return '0'+index
        }
        fun side(key:Int)=(key%4)/2
        fun read(code:String):BellSong? {
            if(code.length !in 6..10 || code.length%2!=0 || code[0] !in '0'..'4' || code.any {it !in '0'..'7'})return null
            val cut=code.length/2+1
            return BellSong(code[0]-'0',code.substring(1,cut),code.substring(cut))
        }
        // Short anacruses, paired notes and pauses give each caller a voice.
        // Subsequent phrases inherit the contour of the player's last answer.
        private val tunes=listOf("063","7115","0032","4726","13670")
        private val meters=listOf("2451","5423","2125","6353","1335")
        private val left="0415"
        private val right="2637"
        fun invitation(turn:Int,old:BellSong?):BellSong{
            val voice=turn%5
            if(turn<5){
                val tune=tunes[voice]
                return BellSong(voice,tune,meters[voice].take(tune.length-1))
            }
            var seed=(turn+17)*137 + (old?.tune?.toIntOrNull()?:0)
            fun draw(limit:Int):Int {seed=(seed*48271+13) and 0x7fffffff;return (seed ushr 9)%limit}
            val n=3+draw(3)
            var tune="";var gaps=""
            for(j in 0 until n){
                var side=if(j==0 && old!=null)side(old.key(old.tune.lastIndex)) else draw(2)
                if(j>=2&&side(tune[j-1]-'0')==side(tune[j-2]-'0'))side=1-side(tune[j-1]-'0')
                val options=if(side==0)left else right
                val pos=draw(4)
                tune+=if(tune.lastOrNull()==options[pos])options[(pos+1)%4] else options[pos]
                if(j>0)gaps+=if(j==1 || draw(3)>0)meters[voice][j-1] else '1'+draw(6)
            }
            return BellSong(voice,tune,gaps)
        }
    }
}

internal object WinterPost {
    val animals=listOf("雪兔","小狐狸","小驯鹿","小白熊","知更鸟")
    // One small incident, then two different ways of answering it.
    private val ask=listOf(
        "我跺了跺脚，桥那头也在下雪吗？",
        "毛线滚进了夜里，能帮我牵住另一头吗？",
        "脖子上的小铃铛，能叫醒星星吗？",
        "风有点大，陪我把灯送回家吧。",
        "我把歌留在屋檐下了。你捡到了吗？",
        "听，谁在学我的脚步？",
        "今晚的风，把我的尾巴吹成了一支笔。",
        "月亮睡着了。我们轻一点，好吗？",
        "我的影子怕黑。给它唱一小段吧。",
        "出发以前，我想学一首你的歌。")
    private val answer=listOf(
        "桥那边，也落下了一模一样的脚印。",
        "抓到了！我们牵的是同一根线。",
        "两串铃声在星星上碰了头。",
        "两盏小灯，一步一步走到了家。",
        "屋檐下的歌，一颗音也没丢。")
    private val different=listOf(
        "桥下的鱼学会了你的新歌。",
        "这回，毛线打了一个从没见过的结。",
        "我把你的新调子系在了鹿角上。",
        "影子跟着你的曲子，偷偷跳起了舞。",
        "这首新歌，我想带去南方。")
    fun question(i:Int)=ask[i%ask.size]
    fun answer(i:Int,together:Boolean)=if(together)answer[i] else different[i]
    val postcards=listOf(
        "最后一块姜饼，烤成了你的鹿角。","雪地上有两行脚印，一行是写给你的。",
        "小木马等你睡着，才敢跑出橱窗。","今晚的冰面上，多了一双小小的鞋印。",
        "糖纸别扔，月亮喜欢听它响。","这根琴弦，是从流星尾巴上借的。",
        "我数过了。天上比昨天多一颗星。","我给最后一盏灯留了个小鱼形的影子。")
}
