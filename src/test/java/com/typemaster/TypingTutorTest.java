package com.typemaster;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class TypingTutorTest {

    @Test
    void testCountCorrectChars() {
        // 完全相同
        assertEquals(5, TypingTutor.countCorrectChars("hello", "hello"));

        // 部分正确：hella vs hello -> 前4个字符匹配
        assertEquals(4, TypingTutor.countCorrectChars("hella", "hello"));

        // 输入比原文短：hel vs hello -> 前3个匹配
        assertEquals(3, TypingTutor.countCorrectChars("hel", "hello"));

        // 输入比原文长，多出部分不计入正确
        assertEquals(5, TypingTutor.countCorrectChars("hello world", "hello"));

        // 中英文混合：你好ab vs 你好ac -> 前3个字符匹配（你、好、a）
        assertEquals(3, TypingTutor.countCorrectChars("你好ab", "你好ac"));

        // 空字符串边界情况
        assertEquals(0, TypingTutor.countCorrectChars("", "abc"));
        assertEquals(0, TypingTutor.countCorrectChars("abc", ""));

        // 额外测试：完全不同
        assertEquals(0, TypingTutor.countCorrectChars("abc", "def"));
    }
}