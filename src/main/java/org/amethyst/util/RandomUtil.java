/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.util;

import java.util.Random;

/**
 * A simple utility class for random generation
 * 
 * @author Mattia Tibaldi
 */
public class RandomUtil {

    /**
     * Return a random string with upper letters and numbers
     * 
     * @param lenght the output string lenght
     * @return the random string
     */
    public static String getRandomString(final int lenght) {
        final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890";
        StringBuilder salt = new StringBuilder();
        Random rnd = new Random();
        while (salt.length() < lenght) { 
            int index = (int) (rnd.nextFloat() * CHARS.length());
            salt.append(CHARS.charAt(index));
        }
        return salt.toString();
    }
    
}
