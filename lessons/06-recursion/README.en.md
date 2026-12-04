<a id="6-गुणनफल-और-पुनरावृत्ति"></a>

# 6. Factorial and recursion

[हिन्दी संस्करण](README.md)

Duration: ४५ minutes. Prerequisites: Lesson 5.

<a id="सीखने-का-उद्देश्य"></a>

## Learning objective

Understand recursion through a base case and progressively smaller problems.

English concept bridge: **recursive call → calling itself**. See the comparison in the [concept map](../concept-map.md).

<a id="कक्षा-की-योजना"></a>

## Lesson plan

| Time | Activity |
| --- | --- |
| ०–५ minutes | Review the previous lesson; describe today's problem in your own words. |
| ५–१५ minutes | Read `example.bhash`; predict the result before running it. |
| १५–२५ minutes | Run the example; make a table of every changing value on paper. |
| २५–४० minutes | Complete `challenge.bhash` in pairs; one student writes and the other explains, then swap roles. |
| ४०–४५ minutes | Check the result and discuss the question below. |

<a id="उदाहरण"></a>

## Example

Run the [example](example.bhash) unchanged first. Then change a number or text and test your prediction.

<a id="अभ्यास-और-चुनौती"></a>

## Exercise and challenge

Complete the factorial program that takes input. Outside ० through २०, print `सीमा से बाहर` and return from the function. This limit is necessary because `पूर्णांक` is 64-bit; larger numbers can overflow. Draw the calls for ३ and compare them with a loop-based solution.

The [unfinished exercise](challenge.bhash) compiles but does not yet solve the challenge. Complete it following the comments. Look at the [reference solution](solution.bhash) after attempting it. These files are independent programs; do not combine them into one multi-file project.

<a id="जाँच-के-उदाहरण"></a>

## Test cases

| Input | Expected result |
| --- | --- |
| ५ | १२० |
| ० | १ |
| 20 | २४३२९०२००८१७६६४०००० |
| २१ | सीमा से बाहर |
| -१ | सीमा से बाहर |

These results are for the completed challenge solution. `example.bhash` has its own separate output.

<a id="मूल्यांकन"></a>

## Assessment

- The program compiles and produces the correct result for all supplied cases.
- The student can explain each main line in their own words.
- The student can identify the corresponding English concept and suggest a new test case.

Exit question: if the input or initial value changes, which line changes the result, and why?

[Return to the course](../README.en.md)
