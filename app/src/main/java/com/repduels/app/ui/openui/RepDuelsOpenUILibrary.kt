package com.repduels.app.ui.openui

import com.openui.compose.OpenUIGroup
import com.openui.compose.OpenUILibrary

/**
 * RepDuels OpenUI component library.
 * Kept in its own file with no Android-only declarations so `openuiExportSpec` can load it on the JVM.
 */
val RepDuelsLibrary = OpenUILibrary(
    root = CoachScreenComponent,
    components = listOf(
        CoachScreenComponent,
        CoachTextComponent,
        CoachMetricRowComponent,
        CoachMetricModel,
        FormCueCardComponent,
        WorkoutPlanCardComponent,
        WorkoutSetModel,
        DuelDrillCardComponent,
        RepDuelsFormComponent,
        RepDuelsTextFieldComponent,
        RepDuelsActionButtonComponent
    ),
    componentGroups = listOf(
        OpenUIGroup(
            name = "Coach",
            components = listOf(
                CoachScreenComponent,
                CoachTextComponent,
                CoachMetricRowComponent,
                FormCueCardComponent,
                WorkoutPlanCardComponent,
                DuelDrillCardComponent
            ),
            notes = listOf(
                "- Always use CoachScreen as the root component.",
                "- Show key angles, pace targets, or rep counts with CoachMetricRow.",
                "- Present biomechanics corrections inside FormCueCard and workout prescriptions inside WorkoutPlanCard."
            )
        ),
        OpenUIGroup(
            name = "Interactive",
            components = listOf(
                RepDuelsFormComponent,
                RepDuelsTextFieldComponent,
                RepDuelsActionButtonComponent
            ),
            notes = listOf(
                "- Put TextField inputs and the submit Button directly in Form's children list."
            )
        )
    )
)
