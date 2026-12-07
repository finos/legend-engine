//  Copyright 2022 Goldman Sachs
//
//  Licensed under the Apache License, Version 2.0 (the "License");
//  you may not use this file except in compliance with the License.
//  You may obtain a copy of the License at
//
//       http://www.apache.org/licenses/LICENSE-2.0
//
//  Unless required by applicable law or agreed to in writing, software
//  distributed under the License is distributed on an "AS IS" BASIS,
//  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
//  See the License for the specific language governing permissions and
//  limitations under the License.

package org.finos.legend.engine.plan.dependencies.util;

import org.eclipse.collections.api.tuple.Pair;
import org.finos.legend.engine.plan.dependencies.domain.date.PureDate;
import org.junit.Assert;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class TestLibrary
{
    @Test
    public void testPartition()
    {
        Pair<List<Integer>, List<Integer>> result = Library.partition(Stream.of(1, 2, 3, 4), i -> i > 2);
        Assert.assertEquals(Arrays.asList(3, 4), result.getOne());
        Assert.assertEquals(Arrays.asList(1, 2), result.getTwo());
    }

    @Test
    public void testPartitionAllMatch()
    {
        Pair<List<Integer>, List<Integer>> result = Library.partition(Stream.of(1, 2), i -> i > 0);
        Assert.assertEquals(Arrays.asList(1, 2), result.getOne());
        Assert.assertEquals(Arrays.asList(), result.getTwo());
    }

    @Test
    public void testPartitionNoneMatch()
    {
        Pair<List<Integer>, List<Integer>> result = Library.partition(Stream.of(1, 2), i -> i > 5);
        Assert.assertEquals(Arrays.asList(), result.getOne());
        Assert.assertEquals(Arrays.asList(1, 2), result.getTwo());
    }

    @Test
    public void testSplitEmptyToken()
    {
        List<String> res = Library.split("abc", "");
        List<String> expected = Arrays.asList("abc");
        Assert.assertEquals(expected, res);
    }

    @Test
    public void testSplitSingleCharToken()
    {
        List<String> res = Library.split("abc", "b");
        List<String> expected = Arrays.asList("a", "c");
        Assert.assertEquals(expected, res);
    }

    @Test
    public void testSplitMultiCharToken()
    {
        List<String> res = Library.split("abcdefabcdefabc", "def");
        List<String> expected = Arrays.asList("abc", "abc", "abc");
        Assert.assertEquals(expected, res);
    }

    @Test
    public void testAt()
    {
        Assert.assertEquals("a", Library.at("a", 0));
        Assert.assertEquals("a", Library.at(Arrays.asList("a", "b"), 0));

        try
        {
            Library.at("a", 1);
        }
        catch (Exception e)
        {
            String expectedErrorMsg = "The system is trying to get an element at offset 1 where the collection is of size 1";
            Assert.assertEquals(expectedErrorMsg, e.getMessage());
        }
        try
        {
            Library.at("a", -1);
        }
        catch (Exception e)
        {
            String expectedErrorMsg = "The system is trying to get an element at offset -1 where the collection is of size 1";
            Assert.assertEquals(expectedErrorMsg, e.getMessage());
        }
        try
        {
            Library.at(null, 0);
        }
        catch (Exception e)
        {
            String expectedErrorMsg = "The system is trying to get an element at offset 0 where the collection is of size 0";
            Assert.assertEquals(expectedErrorMsg, e.getMessage());
        }
    }

    @Test
    public void testIndexOf()
    {
        Integer testIndexOfOneElement = Library.indexOf("a", "a");
        Integer expectedTestIndexOfOneElement = 0;
        Assert.assertEquals(expectedTestIndexOfOneElement, testIndexOfOneElement);

        Integer expected = -1;
        Assert.assertEquals(expected, Library.indexOf(null, "b"));
        Assert.assertEquals(expected, Library.indexOf("a", "b"));
        Assert.assertEquals(expected, Library.indexOf(Arrays.asList("a", "b"), "c"));
    }

    @Test
    public void testFormatDate()
    {
        PureDate date = PureDate.parsePureDate("2014-03-10T13:07:44.07");
        Assert.assertEquals("on 2014-03-10 13:07", Library.format("on %t{yyyy-MM-dd?[\" \"HH:mm]}", Arrays.asList(date)));

        // a date pattern ends at the first brace outside quotes, and a backslash inside quotes makes text of the
        // character after it, which is the only way to write a quote there, including as a sub-second fill
        Assert.assertEquals("on 2014} at x", Library.format("on %t{yyyy\"}\"} at %s", Arrays.asList(date, "x")));
        Assert.assertEquals("on 2014a\"b at x", Library.format("on %t{yyyy\"a\\\"b\"} at %s", Arrays.asList(date, "x")));
        Assert.assertEquals("on 07\"\" at x", Library.format("on %t{S(4,4,\"\\\"\")} at %s", Arrays.asList(date, "x")));
    }

    @Test
    public void testMonthNumber()
    {
        Assert.assertEquals(12L, Library.monthNumber(PureDate.parsePureDate("2018-12-31")));
        Assert.assertEquals(2L, Library.monthNumber(PureDate.parsePureDate("1973-02")));
    }

    @Test
    public void testMonthNumberOfYearOnlyDate()
    {
        IllegalArgumentException e = Assert.assertThrows(IllegalArgumentException.class, () -> Library.monthNumber(PureDate.parsePureDate("2017")));
        Assert.assertEquals("Cannot get month for 2017", e.getMessage());
    }

    @Test
    public void testMinusOfLongList()
    {
        Assert.assertEquals(2L, Library.minus(Arrays.asList(7L, 5L)));
        Assert.assertEquals(-2L, Library.minus(Arrays.asList(7L, 5L, 4L)));
    }

    @Test
    public void testMinusOfDoubleList()
    {
        Assert.assertEquals(2.0, Library.minus(Arrays.asList(7.0, 5.0)));
    }

    @Test
    public void testMinusOfBigDecimalList()
    {
        Assert.assertEquals(BigDecimal.valueOf(2), Library.minus(Arrays.asList(BigDecimal.valueOf(7), BigDecimal.valueOf(5))));
    }

    @Test
    public void testMinusOfEmptyList()
    {
        Assert.assertEquals(0, Library.minus(Arrays.<Long>asList()));
    }

    @Test
    public void testMinusOfSingleElementList()
    {
        // generated code never takes this path for unary minus (it uses plain negation instead),
        // so this exercises the method's own fallback, which widens through double
        Assert.assertEquals(-7.0, Library.minus(Arrays.asList(7L)));
    }

    @Test
    public void testDivideByZero()
    {
        assertDivisionByZero("Cannot divide 1 by zero", () -> Library.divide(1L, 0L));
        assertDivisionByZero("Cannot divide 2.0 by zero", () -> Library.divide(2.0, 0L));
        assertDivisionByZero("Cannot divide 1.0 by zero", () -> Library.divide(1.0, 0.0));
        assertDivisionByZero("Cannot divide 1.0 by zero", () -> Library.divide(new BigDecimal("1.0"), new BigDecimal("0.0")));
    }

    @Test
    public void testRemByZero()
    {
        assertDivisionByZero("Cannot divide 5 by zero", () -> Library.rem(5L, 0L));
        assertDivisionByZero("Cannot divide 5.5 by zero", () -> Library.rem(5.5, 0L));
        assertDivisionByZero("Cannot divide 5.5 by zero", () -> Library.rem(new BigDecimal("5.5"), new BigDecimal("0")));
    }

    private static void assertDivisionByZero(String expectedMessage, ThrowingRunnable division)
    {
        RuntimeException e = Assert.assertThrows(RuntimeException.class, division);
        Assert.assertEquals(expectedMessage, e.getMessage());
    }

    @Test
    public void testCopyOneTakesTheChangeOrTheCurrentValue()
    {
        Map<String, Object> set = Library.copyChanges("name", "Rex", "nickname", null);
        Supplier<String> notProvided = () ->
        {
            throw new IllegalStateException("Property 'name' is not provided by this plan");
        };
        Assert.assertEquals("Rex", Library.copyOne(set, "name", notProvided));
        Assert.assertNull(Library.copyOne(set, "nickname", () -> "Fi"));
        Assert.assertEquals("Collie", Library.copyOne(set, "breed", () -> "Collie"));
    }

    @Test
    public void testCopyManyReplacesAppendsOrCopies()
    {
        List<String> current = new ArrayList<>(Arrays.asList("good"));
        Map<String, Object> none = Collections.emptyMap();
        Assert.assertEquals(Arrays.asList("new"), Library.copyMany(Library.copyChanges("tags", Arrays.asList("new")), none, "tags", () -> current));
        Assert.assertEquals(Collections.emptyList(), Library.copyMany(Library.copyChanges("tags", null), none, "tags", () -> current));
        Assert.assertEquals(Arrays.asList("good", "copied"), Library.copyMany(none, Library.copyChanges("tags", Arrays.asList("copied")), "tags", () -> current));
        Assert.assertNotSame(current, Library.copyMany(none, none, "tags", () -> current));
    }
}
