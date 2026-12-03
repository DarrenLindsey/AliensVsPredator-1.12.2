package org.avp.entity.joe;

/** A running statement. tick() returns true when it's finished. */
interface JoeTask
{
    boolean tick();

    String describe();
}
