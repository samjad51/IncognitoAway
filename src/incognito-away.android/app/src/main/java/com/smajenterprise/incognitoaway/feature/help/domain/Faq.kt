package com.smajenterprise.incognitoaway.feature.help.domain

import android.app.Activity

/** A question and its answer. [links] are buttons that open the screens the answer talks about. */
class Faq(val question: String, val answer: String, val links: List<FaqLink> = emptyList())

class FaqLink(val label: String, val open: (Activity) -> Unit)

class FaqGroup(val title: String, val items: List<Faq>)
