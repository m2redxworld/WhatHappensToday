package com.m2redx.whtandroid.core.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/**
 * For text that something next to it already says to screen readers.
 *
 * Not `hideFromAccessibility()`: with it, TalkBack skipped the tabs and could not get past the last one.
 */
fun Modifier.saidElsewhere() = clearAndSetSemantics {}

/** For chips of which only one can be chosen. On their own they say that they are checkboxes. */
fun Modifier.singleChoice() = semantics { role = Role.RadioButton }

/** Names a text field that has only a [Placeholder], which is gone once something is typed. */
fun Modifier.fieldName(name: String) = semantics { contentDescription = name }

@Composable
fun Placeholder(text: String) = Text(text, modifier = Modifier.saidElsewhere())
