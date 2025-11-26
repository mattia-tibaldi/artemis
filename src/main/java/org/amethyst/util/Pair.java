package org.amethyst.util;

/**
 * Simple Pair class implementation
 * 
 * @author Mattia Tibaldi
 */
public class Pair<T1, T2> {
    
    public final T1 key;
    public final T2 value;

    public Pair(final T1 key, final T2 value) {
        this.key = key;
        this.value = value;
    }

}
