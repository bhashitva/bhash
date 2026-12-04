<a id="5-फलन-और-वापसी"></a>

# 5. Functions and return values

[हिन्दी संस्करण](README.md)

Duration: ४५ minutes. Prerequisites: Lesson 4.

<a id="सीखने-का-उद्देश्य"></a>

## Learning objective

Write reusable functions with parameters and a return type.

English concept bridge: **फलन / लौटाओ → function / return**. See the comparison in the [concept map](../concept-map.md).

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

Read two integers and return the larger value from a `बड़ा` function. If they are equal, return that value. Explain why the next line of the function does not execute after `लौटाओ`.

The [unfinished exercise](challenge.bhash) compiles but does not yet solve the challenge. Complete it following the comments. Look at the [reference solution](solution.bhash) after attempting it. These files are independent programs; do not combine them into one multi-file project.

<a id="जाँच-के-उदाहरण"></a>

## Test cases

| Input | Expected result |
| --- | --- |
| ३ / ९ | ९ |
| ७ / ७ | ७ |
| -५ / -२ | -२ |

These results are for the completed challenge solution. `example.bhash` has its own separate output.

<a id="अतिरिक्त-अभ्यास-बस-में-जगह"></a>

## Extra exercise: seats on a bus

Each bus on a school trip seats २४ students. How many buses are needed for ४८ students? What changes when one more student joins?

1. Write answers for ०, २३, २४, and २५ students on paper. Record the quotient and remainder each time.
2. Run the [bus-count example](bus-groups.bhash) separately. Supply the student count (० or more) on the first line and the seats per bus (१ or more) on the second.
3. Compare results for ४८ and ४९. Which answer would be wrong if you always added १ to the quotient? Explain in your own words.

For teachers: the answers for ०, २३, २४, and २५ are ०, १, १, and २ respectively. For ४८, both buses are full. For ४९, the remaining student needs a third bus.

<a id="मूल्यांकन"></a>

## Assessment

- The program compiles and produces the correct result for all supplied cases.
- The student can explain each main line in their own words.
- The student can identify the corresponding English concept and suggest a new test case.

Exit question: if the input or initial value changes, which line changes the result, and why?

[Return to the course](../README.en.md)
