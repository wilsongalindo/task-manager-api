package com.taskmanager.application.taskstate;

import com.taskmanager.domain.TaskStatus;

/** Immutable edge key for the task status state machine ({@code from} -&gt; {@code to}). */
public record TransitionKey(TaskStatus from, TaskStatus to) {}
