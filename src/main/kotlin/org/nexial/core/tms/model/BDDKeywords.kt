package org.nexial.core.tms.model

/**
 * Enum to store the various keywords used in BDD
 */
enum class BDDKeywords(val keyword: String) {
    FEATURE("FEATURE"),
    RULE("RULE"),
    GIVEN("GIVEN"),
    SCENARIO("SCENARIO"),
    EXAMPLE("EXAMPLE"),
    WHEN("WHEN"),
    THEN("THEN"),
    AND("AND"),
    BUT("BUT"),
    BACKGROUND("BACKGROUND"),
    SCENARIO_OUTLINE("SCENARIO OUTLINE");

}