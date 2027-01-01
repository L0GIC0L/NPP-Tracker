package io.github.l0gic0l.npptracker.data

import java.time.LocalDate

/** A reactor that is not built yet, with what its owner has asked the NRC for. */
data class NewReactor(
    val id: String,
    val name: String,
    val applicant: String,
    val location: String,
    val state: String,
    /** Null when the application is for the site alone. */
    val design: String?,
    val units: Int?,
    /** Electric power of all units together, where the NRC gives it. */
    val capacityMwe: Int?,
    /** Heat of all units together, for reactors that are not rated by their electric power. */
    val thermalMwt: Int?,
    /** True for test and research reactors. */
    val research: Boolean,
    /** What was asked for, such as "Construction permit". */
    val asks: String,
    /** When the NRC granted it, or null while the review is open. */
    val issued: LocalDate?,
    val milestones: List<Milestone>,
    val nrcUrl: String,
) {
    /** The first step that has not been taken. */
    val next: Milestone? get() = milestones.firstOrNull { !it.done }
}

data class NewReactorData(
    /** When the list was last compared with the NRC's pages. */
    val updated: LocalDate,
    val projects: List<NewReactor>,
) {
    val inReview: List<NewReactor> get() = projects.filter { it.issued == null }

    /** The latest permit first. */
    val permitted: List<NewReactor> get() = projects.filter { it.issued != null }.sortedByDescending { it.issued }
}
