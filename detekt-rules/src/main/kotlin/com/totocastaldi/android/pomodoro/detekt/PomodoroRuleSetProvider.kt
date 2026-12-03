package com.totocastaldi.android.pomodoro.detekt

import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.RuleSet
import io.gitlab.arturbosch.detekt.api.RuleSetProvider

/** Project rules run by detekt in the quality gate. */
class PomodoroRuleSetProvider : RuleSetProvider {
    override val ruleSetId: String = "pomodoro"

    override fun instance(config: Config): RuleSet = RuleSet(ruleSetId, listOf(HardcodedComposeText(config)))
}
