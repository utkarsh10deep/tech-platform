package com.flexiwms.platform.infrastructure.data;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.concurrent.atomic.AtomicInteger;

public class ObjectPoolItemBookKeeping {

    @JsonIgnore
    private ObjectPoolItemStateValue objectPoolItemState = ObjectPoolItemStateValue.INITIALIZED;

    @JsonIgnore
    private final AtomicInteger objectPoolItemReferenceCount = new AtomicInteger(0);

    public ObjectPoolItemStateValue getState() {
        return this.objectPoolItemState;
    }

    public void setState(ObjectPoolItemStateValue transitionState) {
        if (this.getState() != null) {
            ObjectPoolItemStateValue currentState = this.getState();
            validateStateTransition(currentState, transitionState);
        }
        this.objectPoolItemState = transitionState;
    }

    public static void validateStateTransition(ObjectPoolItemStateValue currentState, ObjectPoolItemStateValue transitionState) {
        if(isStateTransitionToSelf(currentState, transitionState)) {
            throw new IllegalStateException(String.format("Object in the pool cannot transition to itself"));
        }
    }

    public static boolean isStateTransitionToSelf(ObjectPoolItemStateValue currentState, ObjectPoolItemStateValue transitionState) {
        return currentState == transitionState;
    }

    public final int acquireReference() {
        return this.objectPoolItemReferenceCount.incrementAndGet();
    }

    public final int releaseReference() {
        return this.objectPoolItemReferenceCount.decrementAndGet();
    }

    public final int currentReferenceCount() {
        return this.objectPoolItemReferenceCount.get();
    }




}
