<a id="11-त्रुटि-से-उबरना"></a>

# 11. Recovering from errors

[हिन्दी संस्करण](README.md)

Duration: ४५ minutes. Prerequisites: Lessons 3 and 10.

<a id="सीखने-का-उद्देश्य"></a>

## Learning objective

Distinguish a failed function from guaranteed cleanup.

English concept bridge: **प्रयास / पकड़ो / अंततः → try / catch / finally**. See the comparison in the [concept map](../concept-map.md).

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

Read an age. Throw an exception for a negative age. Print `अमान्य` if reading or validation fails. Print `समाप्त` at the end of every normal completion path. Forcibly stopping a browser worker can prevent cleanup.

The [unfinished exercise](challenge.bhash) compiles but does not yet solve the challenge. Complete it following the comments. Look at the [reference solution](solution.bhash) after attempting it. These files are independent programs; do not combine them into one multi-file project.

<a id="जाँच-के-उदाहरण"></a>

## Test cases

| Input | Expected result |
| --- | --- |
| १२ | १२ / समाप्त |
| -१ | अमान्य / समाप्त |
| abc | अमान्य / समाप्त |

These results are for the completed challenge solution. `example.bhash` has its own separate output.

<a id="मूल्यांकन"></a>

## Assessment

- The program compiles and produces the correct result for all supplied cases.
- The student can explain each main line in their own words.
- The student can identify the corresponding English concept and suggest a new test case.

Exit question: if the input or initial value changes, which line changes the result, and why?

[Return to the course](../README.en.md)
