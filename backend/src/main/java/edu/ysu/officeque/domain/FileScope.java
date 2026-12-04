package edu.ysu.officeque.domain;

/** CHAT files are private to the two participants; MATERIAL and ANNOUNCEMENT files are readable by signed-in users. */
public enum FileScope { MATERIAL, CHAT, ANNOUNCEMENT }
