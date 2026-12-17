package art.yuletide.antlerpost

import androidx.compose.ui.unit.dp
import art.yuletide.antlerpost.content.*
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.*

fun mainApp(scope: SpatialAppScope) = with(scope) {
    val desk = Desk()
    DefaultStage { PicoTheme { HomeStage(desk) } }
    WindowContainer(
        id=Desk.MAIL, form=Form.Planar, enableMaterialBackground=false,
        defaultSize=WindowContainerSize(608.dp,390.dp)
    ) { PicoTheme { LetterBox(desk) } }
    WindowContainer(
        id=Desk.PAIR, form=Form.Planar, enableMaterialBackground=false,
        defaultSize=WindowContainerSize(498.dp,358.dp),
        placement={
            containers.firstOrNull { it.id == Desk.MAIL }?.let { Placement.top(it,16.dp) }
                ?: Placement.none()
        }
    ) { PicoTheme { Duet(desk) } }
}
