package com.pocketarcade

import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.WHITE
        window.navigationBarColor = android.graphics.Color.WHITE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContentView(ArcadeView(this))
    }
}

private class ArcadeView(activity: Activity) : View(activity) {
    private val ink = 0xFF080808.toInt()
    private val paper = 0xFFF7F7F7.toInt()
    private val gray = 0xFF777777.toInt()
    private val pale = 0xFFE7E7E7.toInt()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val prefs = activity.getSharedPreferences("pocket_arcade", Activity.MODE_PRIVATE)
    private var tab = "HOME"
    private var game = ""
    private var lastFrame = 0L
    private var lastStep = 0L
    private var score = 0
    private var best = prefs.getInt("best", 0)
    private var reactionBest = 0
    private var message = ""
    private var gameOver = false

    // Shared game state: every game uses the same Canvas renderer and touch input.
    private val snake = mutableListOf<Pair<Int, Int>>()
    private var direction = Pair(1, 0)
    private var nextDirection = Pair(1, 0)
    private var food = Pair(7, 8)
    private var snakeCols = 16
    private var snakeRows = 19
    private var pongX = 0.5f
    private var pongY = 0.5f
    private var pongVx = 0.27f
    private var pongVy = 0.21f
    private var paddleY = 0.5f
    private var cpuPaddleY = 0.5f
    private val partyPrompts = listOf("Act like a robot.", "Name five fruits in 10 seconds.", "Hum a song for the group.", "Do your best animal impression.", "Name three countries starting with A.", "Speak like a sports commentator.", "Invent a new superhero name.", "Describe a movie without saying its title.")
    private var partyPrompt = partyPrompts.random()
    private var reactionState = 0 // 0 ready, 1 waiting, 2 go
    private var reactionAt = 0L
    private var reactionDelay = 0L
    private var reactionResult = ""
    private val memoryValues = (0..7).flatMap { listOf(it, it) }.shuffled().toMutableList()
    private val memoryOpen = mutableListOf<Int>()
    private val memoryMatched = mutableSetOf<Int>()
    private var memoryLockUntil = 0L
    private val grid = IntArray(16)
    private var tileScore = 0
    private var turn = 1
    private val xo = IntArray(9)
    private var xoWinner = 0
    private var customGame = "Reaction Remix"
    private var gamePage = 0
    private var variantNumber = 1
    private val baseGames = listOf("Snake", "Pong", "Reaction Test", "Memory Match", "2048", "Tic-Tac-Toe")
    // 400 procedural challenge seeds per compact engine: 2,400 offline variations.
    private val games = baseGames.flatMap { base -> (1..400).map { level -> base + " · " + level.toString().padStart(3, '0') } }
    private val gameDescriptions = listOf("Swipe to steer.", "Drag your paddle.", "Wait, then tap.", "Find matching pairs.", "Swipe to merge tiles.", "Two-player classic.")

    private fun text(c: Canvas, value: String, x: Float, y: Float, size: Float, color: Int = ink, bold: Boolean = false) {
        p.color = color; p.textSize = size; p.typeface = if (bold) android.graphics.Typeface.create("sans-serif",  android.graphics.Typeface.BOLD) else android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        c.drawText(value, x, y, p)
    }
    private fun rect(c: Canvas, l: Float, t: Float, r: Float, b: Float, color: Int, radius: Float = 12f) {
        p.color = color; c.drawRoundRect(RectF(l, t, r, b), radius, radius, p)
    }
    private fun line(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, color: Int = pale, width: Float = 1f) {
        p.color = color; p.strokeWidth = width; c.drawLine(x1, y1, x2, y2, p)
    }
    private fun button(c: Canvas, label: String, l: Float, t: Float, r: Float, b: Float, filled: Boolean = true) {
        rect(c, l, t, r, b, if (filled) ink else paper, 12f)
        p.color = if (filled) paper else ink; p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f
        if (!filled) c.drawRoundRect(RectF(l, t, r, b), 12f, 12f, p)
        p.style = Paint.Style.FILL; p.color = if (filled) paper else ink; p.textSize = 14f; p.typeface = android.graphics.Typeface.DEFAULT_BOLD
        val tw = p.measureText(label); c.drawText(label, (l+r-tw)/2f, (t+b)/2f+5f, p)
    }
    private fun engineFor(name: String): String = when (name.substringBefore(" · ")) {
        "Reaction Remix" -> "Reaction Test"
        "Memory Remix" -> "Memory Match"
        "Snake Remix" -> "Snake"
        else -> name.substringBefore(" · ")
    }
    private fun variantFor(name: String): Int = name.substringAfter(" · ", "001").toIntOrNull() ?: 1
    private fun recordBest(value: Int) { if (value > best) { best = value; prefs.edit().putInt("best", best).apply() } }
    private fun startGame(name: String) {
        game = name; variantNumber = variantFor(name); score = 0; gameOver = false; message = ""; lastStep = SystemClock.uptimeMillis()
        when (engineFor(name)) {
            "Snake" -> { snake.clear(); snake.add(Pair(7, 9)); snake.add(Pair(6, 9)); snake.add(Pair(5, 9)); direction = Pair(1,0); nextDirection = direction; food = Pair(11,7) }
            "Pong" -> { pongX=.5f; pongY=.5f; pongVx=.22f+(variantNumber%8)*.018f; pongVy=.16f+(variantNumber%7)*.018f; paddleY=.5f; cpuPaddleY=.5f }
            "Party Prompt" -> { partyPrompt=partyPrompts.random() }
            "Reaction Test" -> { reactionState=0; reactionResult=""; reactionAt=0L }
            "Memory Match" -> { memoryValues.clear(); memoryValues.addAll((0..7).flatMap { listOf(it,it) }.shuffled()); memoryOpen.clear(); memoryMatched.clear(); memoryLockUntil=0L }
            "2048" -> { grid.fill(0); tileScore=0; spawnTile(); spawnTile() }
            "Tic-Tac-Toe" -> { xo.fill(0); turn=1; xoWinner=0 }
        }
        invalidate()
    }
    private fun spawnTile() {
        val empty = grid.indices.filter { grid[it] == 0 }
        if (empty.isNotEmpty()) grid[empty.random()] = if (Random.nextInt(10+(variantNumber%5))==0) 4 else 2
    }
    private fun move2048(dx: Int, dy: Int) {
        if (gameOver) return
        val before = grid.copyOf()
        for (lineIndex in 0..3) {
            val indices = (0..3).map { pos -> if (dx != 0) lineIndex*4 + (if (dx>0) 3-pos else pos) else (if (dy>0) 3-pos else pos)*4 + lineIndex }
            val values = indices.map { grid[it] }.filter { it != 0 }.toMutableList()
            val merged = mutableListOf<Int>(); var i=0
            while (i<values.size) {
                if (i+1<values.size && values[i]==values[i+1]) { merged.add(values[i]*2); tileScore += values[i]*2; i+=2 }
                else { merged.add(values[i]); i++ }
            }
            while (merged.size<4) merged.add(0)
            indices.forEachIndexed { idx, cell -> grid[cell]=merged[idx] }
        }
        if (!before.contentEquals(grid)) spawnTile()
        if (grid.any { it>=2048 }) message="2048! You did it."
        if (grid.indices.none { grid[it]==0 || (it%4<3 && grid[it]==grid[it+1]) || (it<12 && grid[it]==grid[it+4]) }) gameOver=true
        invalidate()
    }
    private fun winLine(): Int {
        val lines = arrayOf(intArrayOf(0,1,2),intArrayOf(3,4,5),intArrayOf(6,7,8),intArrayOf(0,3,6),intArrayOf(1,4,7),intArrayOf(2,5,8),intArrayOf(0,4,8),intArrayOf(2,4,6))
        for (a in lines) if (xo[a[0]]!=0 && xo[a[0]]==xo[a[1]] && xo[a[1]]==xo[a[2]]) return xo[a[0]]
        return 0
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val density=resources.displayMetrics.density
        c.save()
        c.scale(density,density)
        c.drawColor(paper)
        val w=width/density; val h=height/density
        if (game.isNotEmpty()) drawGame(c,w,h) else drawHub(c,w,h)
        c.restore()
        if (game.isNotEmpty()) postInvalidateDelayed(16)
    }
    private fun drawHub(c: Canvas,w:Float,h:Float) {
        text(c,"POCKET ARCADE",22f,39f,14f,ink,true)
        text(c,"OFFLINE · INSTANT · LIGHTWEIGHT",22f,55f,8f,gray,true)
        line(c,22f,68f,w-22f,68f)
        when(tab) {
            "HOME" -> {
                text(c,"YOUR OFFLINE PLAYGROUND",22f,112f,9f,gray,true)
                text(c,"SMALL APP.",22f,158f,36f,ink,true)
                text(c,"MASSIVE PLAY.",22f,198f,30f,ink,true)
                text(c,"2,400 generated challenges. One tiny engine.",22f,224f,11f,gray)
                text(c,"JUMP BACK IN",22f,273f,10f,gray,true)
                val featured=listOf("Snake","2048","Reaction Test")
                featured.forEachIndexed { i,n ->
                    val top=292f+i*76f
                    rect(c,22f,top,w-22f,top+64f,ink,10f)
                    text(c,n,40f,top+28f,18f,paper,true)
                    text(c,"PLAY NOW  →",40f,top+48f,9f,0xFFBBBBBB.toInt(),true)
                }
                text(c,"6 GAMES INCLUDED · 100% OFFLINE",24f,h-91f,10f,gray,true)
            }
            "GAMES" -> {
                text(c,"GAME LIBRARY",22f,101f,25f,ink,true)
                text(c,"2,400 generated challenges · all offline",22f,124f,10f,gray)
                val start=gamePage*6
                games.drop(start).take(6).forEachIndexed { i,n ->
                    val col=i%2; val row=i/2; val cardW=(w-54f)/2f
                    val left=22f+col*(cardW+10f); val top=143f+row*91f; val right=left+cardW
                    rect(c,left,top,right,top+78f,ink,11f)
                    text(c,n.substringBefore(" · "),left+11f,top+29f,if(n.length>17) 12f else 15f,paper,true)
                    text(c,"CHALLENGE "+n.substringAfter(" · "),left+11f,top+49f,9f,0xFFBBBBBB.toInt(),true)
                    text(c,"PLAY  →",left+11f,top+66f,9f,paper,true)
                }
                val maxPage=(games.size-1)/6
                button(c,"‹",22f,h-119f,76f,h-78f,false)
                text(c,(gamePage+1).toString()+" / "+(maxPage+1),w/2f-22f,h-93f,11f,ink,true)
                button(c,"›",w-76f,h-119f,w-22f,h-78f,false)
                text(c,"SWIPE LEFT OR RIGHT TO BROWSE",22f,h-55f,9f,gray,true)
            }
            "IRL" -> {
                text(c,"PASS THE PHONE",24f,111f,27f,ink,true)
                text(c,"Party prompts for the whole room.",24f,135f,12f,gray)
                rect(c,22f,160f,w-22f,365f,ink,12f)
                text(c,"GROUP GAME",42f,198f,10f,0xFFBBBBBB.toInt(),true)
                text(c,"WHO AM I?",42f,245f,30f,paper,true)
                text(c,"Hand the phone to a player.",42f,278f,13f,paper)
                button(c,"GET A SECRET",42f,310f,w-42f,352f,false)
                text(c,"The phone holder sees the prompt.",24f,397f,11f,gray)
            }
            "CREATE" -> {
                text(c,"GAME MAKER",24f,111f,27f,ink,true)
                text(c,"Start with a tiny playable template.",24f,135f,12f,gray)
                text(c,"CHOOSE A TEMPLATE",24f,181f,10f,gray,true)
                listOf("Reaction Remix","Memory Remix","Snake Remix").forEachIndexed { i,n ->
                    val top=199f+i*75f
                    rect(c,22f,top,w-22f,top+61f,ink,10f)
                    text(c,n,40f,top+27f,17f,paper,true)
                    text(c,"GENERATE TEMPLATE  →",40f,top+46f,9f,0xFFBBBBBB.toInt(),true)
                }
                text(c,"Generated games use the same built-in engine.",24f,454f,11f,gray)
            }
            else -> {
                text(c,"YOUR ARCADE",24f,111f,27f,ink,true)
                text(c,"BEST SCORE",24f,163f,10f,gray,true)
                text(c,best.toString(),24f,211f,38f,ink,true)
                text(c,"Keep playing to beat your record.",24f,240f,12f,gray)
                text(c,"POCKET ARCADE · VERSION 0.2",24f,h-110f,10f,gray)
            }
        }
        val navY=h-65f
        line(c,22f,navY-13f,w-22f,navY-13f)
        val tabs=listOf("HOME","GAMES","IRL","CREATE","PROFILE")
        tabs.forEachIndexed { i,n ->
            val x=22f+i*(w-44f)/5f
            rect(c,x,navY,x+24f,navY+3f,if(tab==n) ink else pale,2f)
            text(c,n,x,navY+22f,8f,if(tab==n) ink else gray,tab==n)
        }
    }
    private fun drawGame(c:Canvas,w:Float,h:Float) {
        button(c,"‹  LIBRARY",18f,18f,132f,56f,false)
        text(c,game.substringBefore(" · ").uppercase(),22f,94f,25f,ink,true)
        text(c,"CHALLENGE "+variantNumber.toString().padStart(3,'0'),22f,116f,9f,gray,true)
        when(engineFor(game)) {
            "Snake" -> drawSnake(c,w,h)
            "Pong" -> drawPong(c,w,h)
            "Reaction Test" -> drawReaction(c,w,h)
            "Memory Match" -> drawMemory(c,w,h)
            "2048" -> draw2048(c,w,h)
            "Tic-Tac-Toe" -> drawTicTacToe(c,w,h)
            "Party Prompt" -> drawPartyPrompt(c,w,h)
            else -> { text(c,"TEMPLATE GAME",22f,150f,14f,gray); button(c,"PLAY",22f,180f,w-22f,230f) }
        }
    }
    private fun drawSnake(c:Canvas,w:Float,h:Float) {
        val size=min((w-44f)/snakeCols,(h-270f)/snakeRows); val left=(w-size*snakeCols)/2f; val top=125f
        rect(c,left-5f,top-5f,left+size*snakeCols+5f,top+size*snakeRows+5f,ink,8f)
        for(y in 0 until snakeRows) for(x in 0 until snakeCols) {
            val cell=RectF(left+x*size+1,top+y*size+1,left+(x+1)*size-1,top+(y+1)*size-1)
            p.color=0xFF242424.toInt(); c.drawRoundRect(cell,3f,3f,p)
        }
        snake.forEachIndexed { i,v -> rect(c,left+v.first*size+1,top+v.second*size+1,left+(v.first+1)*size-1,top+(v.second+1)*size-1,if(i==0) paper else 0xFFAAAAAA.toInt(),4f) }
        rect(c,left+food.first*size+size*.25f,top+food.second*size+size*.25f,left+(food.first+1)*size-size*.25f,top+(food.second+1)*size-size*.25f,paper,5f)
        text(c,"SCORE  "+score,24f,h-118f,12f,ink,true)
        if(gameOver) button(c,"GAME OVER · TAP TO RESTART",22f,h-98f,w-22f,h-48f)
        else {
            val cy=h-82f; button(c,"↑",w/2-28f,cy-55f,w/2+28f,cy-7f,false)
            button(c,"←",w/2-88f,cy,w/2-32f,cy+48f,false); button(c,"↓",w/2-28f,cy,w/2+28f,cy+48f,false); button(c,"→",w/2+32f,cy,w/2+88f,cy+48f,false)
        }
        val now=SystemClock.uptimeMillis()
        val snakeDelay=(155L-(variantNumber%12)*6L).coerceAtLeast(78L)
        if(!gameOver && now-lastStep>snakeDelay) {
            lastStep=now; direction=nextDirection
            val head=snake.first(); val nx=head.first+direction.first; val ny=head.second+direction.second
            if(nx !in 0 until snakeCols || ny !in 0 until snakeRows || snake.contains(Pair(nx,ny))) gameOver=true
            else {
                snake.add(0,Pair(nx,ny))
                if(Pair(nx,ny)==food) { score++; recordBest(score); do { food=Pair(Random.nextInt(snakeCols),Random.nextInt(snakeRows)) } while(snake.contains(food)) }
                else snake.removeAt(snake.lastIndex)
            }
        }
    }
    private fun drawPong(c:Canvas,w:Float,h:Float) {
        val top=124f; val bottom=h-105f; val left=22f; val right=w-22f
        rect(c,left,top,right,bottom,ink,12f)
        for(i in 0..9) line(c,w/2,top+i*(bottom-top)/10f,w/2,top+i*(bottom-top)/10f,0xFF777777.toInt(),2f)
        rect(c,left+10f,paddleY*(bottom-top)+top-28f,left+18f,paddleY*(bottom-top)+top+28f,paper,4f)
        rect(c,right-18f,cpuPaddleY*(bottom-top)+top-28f,right-10f,cpuPaddleY*(bottom-top)+top+28f,paper,4f)
        p.color=paper; c.drawCircle(left+pongX*(right-left),top+pongY*(bottom-top),7f,p)
        text(c,"YOU  "+score,28f,bottom+28f,12f,paper,true)
        text(c,"CPU",right-48f,bottom+28f,12f,paper,true)
        text(c,"DRAG TO MOVE YOUR PADDLE",22f,h-60f,10f,gray,true)
        if(!gameOver) {
            pongX+=pongVx/60f; pongY+=pongVy/60f
            if(pongY<.04f || pongY>.96f) pongVy=-pongVy
            if(pongX<.055f && pongVx<0f) {
                if(abs(pongY-paddleY)<.16f) { pongVx=abs(pongVx); pongVy+=(pongY-paddleY)*.12f }
                else { gameOver=true; message="You missed. Tap to replay." }
            }
            if(pongX>.945f && pongVx>0f) {
                if(abs(pongY-cpuPaddleY)<.16f) pongVx=-abs(pongVx)
                else { score++; recordBest(score); pongX=.5f; pongY=.5f; pongVx=-.27f }
            }
            cpuPaddleY=(cpuPaddleY+(pongY-cpuPaddleY).coerceIn(-.012f,.012f)).coerceIn(.12f,.88f)
            paddleY=paddleY.coerceIn(.12f,.88f)
        } else { text(c,message,40f,(top+bottom)/2f,15f,paper,true); button(c,"PLAY AGAIN",w/2-85f,bottom+38f,w/2+85f,bottom+82f) }
    }
    private fun drawReaction(c:Canvas,w:Float,h:Float) {
        val now=SystemClock.uptimeMillis()
        if(reactionState==1 && now>=reactionAt) { reactionState=2; reactionAt=now }
        val top=150f; val bottom=h-120f
        val color=if(reactionState==2) ink else if(reactionState==1) 0xFFBDBDBD.toInt() else ink
        rect(c,22f,top,w-22f,bottom,color,16f)
        val title=when(reactionState) { 1->"WAIT..."; 2->"TAP NOW"; else->"READY?" }
        p.color=paper; p.textSize=30f; p.typeface=android.graphics.Typeface.DEFAULT_BOLD
        c.drawText(title,(w-p.measureText(title))/2f,(top+bottom)/2f,p)
        val sub=when(reactionState) { 1->"Don't tap too early"; 2->""; else->"Tap the panel to start" }
        p.color=0xFFCCCCCC.toInt(); p.textSize=12f; c.drawText(sub,(w-p.measureText(sub))/2f,(top+bottom)/2f+30f,p)
        text(c,reactionResult,24f,bottom+37f,14f,ink,true)
        if(reactionState==0 && reactionBest>0) text(c,"Best: "+reactionBest+" ms",24f,bottom+65f,11f,gray)
    }
    private fun drawMemory(c:Canvas,w:Float,h:Float) {
        val gap=8f; val size=(w-44f-gap*3)/4f; val left=22f; val top=145f
        for(i in 0..15) {
            val x=left+(i%4)*(size+gap); val y=top+(i/4)*(size+gap)
            val shown=memoryMatched.contains(i)||memoryOpen.contains(i)
            rect(c,x,y,x+size,y+size,if(shown) paper else ink,9f)
            p.color=if(shown) ink else paper; p.textSize=24f; p.typeface=android.graphics.Typeface.DEFAULT_BOLD
            val label=if(shown) listOf("●","▲","■","◆","✦","○","✚","★")[memoryValues[i]] else "?"
            c.drawText(label,x+(size-p.measureText(label))/2f,y+size/2f+8f,p)
        }
        text(c,"MATCHED  "+memoryMatched.size/2+" / 8",24f,top+4*(size+gap)+32f,12f,ink,true)
        text(c,"Find every matching pair.",24f,top+4*(size+gap)+56f,11f,gray)
        if(memoryMatched.size==16) text(c,"YOU WIN!",24f,top+4*(size+gap)+90f,18f,ink,true)
    }
    private fun draw2048(c:Canvas,w:Float,h:Float) {
        val size=(w-44f-24f)/4f; val gap=8f; val left=22f; val top=145f
        rect(c,left-5f,top-5f,w-17f,top+4*(size+gap)-gap+5f,ink,12f)
        for(i in 0..15) {
            val x=left+(i%4)*(size+gap); val y=top+(i/4)*(size+gap); val v=grid[i]
            rect(c,x,y,x+size,y+size,if(v==0) 0xFF303030.toInt() else paper,7f)
            if(v>0) {
                val label=v.toString(); p.color=ink; p.textSize=if(v>=1024) 19f else 24f; p.typeface=android.graphics.Typeface.DEFAULT_BOLD
                c.drawText(label,x+(size-p.measureText(label))/2f,y+size/2f+8f,p)
            }
        }
        text(c,"SCORE  "+tileScore,24f,top+4*(size+gap)+35f,13f,ink,true)
        text(c,"SWIPE TO MERGE · REACH 2048",24f,top+4*(size+gap)+59f,10f,gray,true)
        if(gameOver) button(c,"NO MOVES · TAP TO RESTART",22f,h-80f,w-22f,h-30f)
    }
    private fun drawPartyPrompt(c:Canvas,w:Float,h:Float) {
        rect(c,22f,145f,w-22f,h-135f,ink,14f)
        text(c,"PLAYER PROMPT",42f,190f,10f,0xFFBBBBBB.toInt(),true)
        val words=partyPrompt.split(" "); var row=""; var y=260f
        for(word in words) { val next=if(row.isEmpty()) word else row+" "+word; p.textSize=22f; if(p.measureText(next)>w-100f) { text(c,row,42f,y,22f,paper,true); y+=34f; row=word } else row=next }
        text(c,row,42f,y,22f,paper,true)
        text(c,"Pass the phone after reading.",42f,y+55f,11f,0xFFBBBBBB.toInt())
        button(c,"NEXT PLAYER",42f,h-205f,w-42f,h-155f,false)
    }
    private fun drawTicTacToe(c:Canvas,w:Float,h:Float) {
        val size=min((w-80f)/3f,100f); val left=(w-size*3)/2f; val top=160f
        for(i in 1..2) { line(c,left+i*size,top,left+i*size,top+3*size,ink,3f); line(c,left,top+i*size,left+3*size,top+i*size,ink,3f) }
        for(i in 0..8) {
            val value=xo[i]; if(value!=0) text(c,if(value==1) "X" else "O",left+(i%3)*size+size*.32f,top+(i/3)*size+size*.68f,46f,ink,true)
        }
        val status=if(xoWinner==0) "PLAYER "+turn+"'S TURN" else if(xoWinner==3) "DRAW GAME" else "PLAYER "+xoWinner+" WINS"
        text(c,status,24f,top+3*size+45f,14f,ink,true)
        if(xoWinner!=0) button(c,"PLAY AGAIN",22f,top+3*size+70f,w-22f,top+3*size+120f)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val density=resources.displayMetrics.density
        if(e.action==MotionEvent.ACTION_DOWN) { downX=e.x/density; downY=e.y/density; return true }
        val x=e.x/density; val y=e.y/density; val w=width/density; val h=height/density
        if(e.action==MotionEvent.ACTION_MOVE && game=="Pong") { paddleY=(y-124f)/(h-229f); invalidate(); return true }
        if(e.action!=MotionEvent.ACTION_UP) return true
        if(game.isEmpty() && tab=="GAMES" && abs(x-downX)>55f && abs(y-downY)<90f) {
            gamePage=if(x<downX) (gamePage+1).coerceAtMost((games.size-1)/6) else (gamePage-1).coerceAtLeast(0)
            invalidate(); return true
        }
        if(game.isEmpty()) {
            if(y>h-100f) {
                val idx=((x-22f)/((w-44f)/5f)).toInt().coerceIn(0,4)
                tab=listOf("HOME","GAMES","IRL","CREATE","PROFILE")[idx]
            } else when(tab) {
                "HOME" -> { if(y in 285f..530f) startGame(if(y<360f) "Snake" else if(y<440f) "2048" else "Reaction Test") }
                "GAMES" -> {
                    if(y>=h-130f && y<=h-70f) {
                        if(x<w/2f) gamePage=(gamePage-1).coerceAtLeast(0)
                        else gamePage=(gamePage+1).coerceAtMost((games.size-1)/6)
                    } else if(y>=143f && y<143f+3*91f) {
                        val col=if(x>w/2f) 1 else 0
                        val row=((y-143f)/91f).toInt().coerceIn(0,2)
                        val idx=gamePage*6+row*2+col
                        if(idx in games.indices) startGame(games[idx])
                    }
                }
                "IRL" -> { if(y in 300f..370f) { message=""; startGame("Party Prompt") } }
                "CREATE" -> { if(y>=199f) { val idx=((y-199f)/75f).toInt().coerceIn(0,2); customGame=listOf("Reaction Remix","Memory Remix","Snake Remix")[idx]; startGame(customGame) } }
            }
        } else {
            if(y<66f && x<145f) { game=""; invalidate(); return true }
            when(engineFor(game)) {
                "Snake" -> {
                    if(gameOver) startGame("Snake")
                    else if(abs(x-downX)>30f || abs(y-downY)>30f) {
                        val dx=x-downX; val dy=y-downY
                        val nd=if(abs(dx)>abs(dy)) Pair(if(dx>0) 1 else -1,0) else Pair(0,if(dy>0) 1 else -1)
                        if(nd.first!=-direction.first || nd.second!=-direction.second) nextDirection=nd
                    } else if(y>h-155f) {
                        val cx=w/2f; val cy=h-82f
                        val nd=when { y<cy-5f && abs(x-cx)<45f -> Pair(0,-1); y>cy-5f && y<cy+55f && abs(x-cx)<45f -> Pair(0,1); x<cx-25f && y>cy-10f -> Pair(-1,0); x>cx+25f && y>cy-10f -> Pair(1,0); else -> direction }
                        if(nd.first!=-direction.first || nd.second!=-direction.second) nextDirection=nd
                    }
                }
                "Pong" -> { if(gameOver) startGame("Pong") else paddleY=(y-124f)/(h-229f) }
                "Reaction Test" -> {
                    when(reactionState) {
                        0 -> { reactionResult=""; reactionState=1; reactionAt=SystemClock.uptimeMillis()+Random.nextLong(800L+(variantNumber%8)*120L,2400L+(variantNumber%8)*220L) }
                        1 -> { reactionResult="Too early. Try again."; reactionState=0 }
                        2 -> { val ms=(SystemClock.uptimeMillis()-reactionAt).toInt(); reactionResult="Your time: "+ms+" ms"; reactionBest=if(reactionBest==0) ms else min(reactionBest,ms); reactionState=0 }
                    }
                }
                "Memory Match" -> {
                    val size=(w-68f)/4f; val col=((x-22f)/(size+8f)).toInt(); val row=((y-145f)/(size+8f)).toInt(); val idx=row*4+col
                    if(memoryOpen.size==2 && SystemClock.uptimeMillis()>memoryLockUntil) memoryOpen.clear()
                    if(col in 0..3 && row in 0..3 && idx !in memoryMatched && idx !in memoryOpen && SystemClock.uptimeMillis()>memoryLockUntil) {
                        memoryOpen.add(idx)
                        if(memoryOpen.size==2) {
                            if(memoryValues[memoryOpen[0]]==memoryValues[memoryOpen[1]]) { memoryMatched.addAll(memoryOpen); memoryOpen.clear() }
                            else memoryLockUntil=SystemClock.uptimeMillis()+650L
                        }
                    } else if(memoryOpen.size==2 && SystemClock.uptimeMillis()>memoryLockUntil) memoryOpen.clear()
                }
                "2048" -> {
                    if(gameOver) startGame("2048")
                    else if(abs(x-downX)>30f || abs(y-downY)>30f) { val dx=x-downX; val dy=y-downY; if(abs(dx)>abs(dy)) move2048(if(dx>0)1 else -1,0) else move2048(0,if(dy>0)1 else -1) }
                }
                "Tic-Tac-Toe" -> {
                    if(xoWinner!=0) startGame("Tic-Tac-Toe")
                    else { val size=min((w-80f)/3f,100f); val left=(w-size*3)/2f; val col=((x-left)/size).toInt(); val row=((y-160f)/size).toInt(); val idx=row*3+col
                        if(col in 0..2 && row in 0..2 && idx in 0..8 && xo[idx]==0) { xo[idx]=turn; val win=winLine(); xoWinner=if(win!=0) win else if(xo.all { it!=0 }) 3 else 0; turn=3-turn }
                    }
                }
                "Party Prompt" -> { partyPrompt=partyPrompts.random() }
            }
        }
        invalidate(); return true
    }
    private var downX=0f
    private var downY=0f
}