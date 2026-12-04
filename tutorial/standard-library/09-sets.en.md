<a id="समुच्चय-set"></a>

# Sets

[हिन्दी संस्करण](09-sets.md)

`समुच्चय<त>` holds distinct members of one type `त`. For example, `समुच्चय<पाठ>` can track whose names are registered for a workshop. Registering a name again does not increase the member count.

The program below compares names registered for two sessions. Run it on JVM, .NET or native. In the Playground, select **पूरा क्रमानुदेश (Full program)** and paste the complete example.

```bhash
आयात मानक.समुच्चय;

फलन मुख्य() -> शून्य {
    स्थिर सुबह: समुच्चय<पाठ> = नया समुच्चय<पाठ>();
    सुबह.जोड़ो("मीरा");
    सुबह.जोड़ो("कबीर");
    लिखो("दोबारा जुड़ा?", सुबह.जोड़ो("मीरा"));
    लिखो("कबीर दर्ज हैं?", सुबह.है("कबीर"));

    स्थिर शाम: समुच्चय<पाठ> = नया समुच्चय<पाठ>();
    शाम.जोड़ो("कबीर");
    शाम.जोड़ो("आशा");

    स्थिर सभी: समुच्चय<पाठ> = सुबह.संघ(शाम);
    प्रत्येक (सभी में नाम: पाठ) { लिखो("किसी भी सत्र में:", नाम); }
    लिखो("दोनों में:", सुबह.प्रतिच्छेद(शाम).तत्व()[०]);
    लिखो("केवल सुबह:", सुबह.अंतर(शाम).तत्व()[०]);

    लिखो("कबीर हटे?", सुबह.हटाओ("कबीर"));
    लिखो("बचे:", सुबह.आकार());
    सुबह.साफ़();
    लिखो("खाली?", सुबह.खाली());
}
```

```text
दोबारा जुड़ा? असत्य
कबीर दर्ज हैं? सत्य
किसी भी सत्र में: मीरा
किसी भी सत्र में: कबीर
किसी भी सत्र में: आशा
दोनों में: कबीर
केवल सुबह: मीरा
कबीर हटे? सत्य
बचे: १
खाली? सत्य
```

<a id="सदस्य-जोड़ना-ढूँढ़ना-और-हटाना"></a>

## Add, find and remove members

- **`जोड़ो(मान)` (Add)** adds a new member and returns `सत्य`. If it already exists, its position remains unchanged and the result is `असत्य`.
- **`है(मान)` (Contains)** returns `सत्य` when the member is present.
- **`हटाओ(मान)` (Remove)** removes a member and returns `सत्य`; an absent member produces `असत्य`. Removing and re-adding puts it at the end.
- **`आकार()` (Size)** returns the member count. **`खाली()` (Is empty)** reports whether that count is zero. **`साफ़()` (Clear)** removes all members.

Membership equality follows the [map-key rules](../../docs/collections.md#maps). Numbers, booleans and text compare by value. Objects and collections compare by identity. Thus two separately constructed objects are two members even when all their fields are equal. Supplying `रिक्त` as a member is an error.

<a id="सदस्यों-पर-चलना"></a>

## Iterate over members

`प्रत्येक` (For each) snapshots the member list at the start and yields members one by one in insertion order. You may add or remove members inside the loop; the active loop continues over its initial list.

**`तत्व()` (Elements)** returns a new `सूची<त>` in the same order. Changing list or set membership does not affect the other's membership. If a member is an object reference, both retain a reference to that same object.

<a id="दो-समुच्चयों-को-मिलाना-या-तुलना-करना"></a>

## Combine or compare two sets

- **`क.संघ(ख)` (Union)** puts `क`'s members first, followed by members of `ख` absent from `क`.
- **`क.प्रतिच्छेद(ख)` (Intersection)** retains only members present in both, ordered as in `क`.
- **`क.अंतर(ख)` (Difference)** retains members of `क` absent from `ख`, also ordered as in `क`. Reversing the direction can change the result.

All three functions take two sets with the same member type and return a new set. Membership of the original sets is preserved.
