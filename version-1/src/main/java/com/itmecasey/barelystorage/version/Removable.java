package com.itmecasey.barelystorage.version;

/** A block entity with things to do before its block is gone, such as dropping what is in it. */
public interface Removable {
    void removing();
}
