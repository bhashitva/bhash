# Playground video on bhashitva.org

[हिन्दी](README-hi.md)

These files contain editable WordPress core blocks for Vineet Srivastava's
playground introduction. The original video remains on YouTube; all educator
links point to WiByte's public class website.

## Publish the companion page

1. Create a WordPress page titled **Bhash Playground Demo with Vineet Srivastava**.
2. Set its slug to **playground-demo** (no parent page). The published URL for page ID 148 is
   `https://bhashitva.org/index.php/playground-demo/`.
3. In the editor's Code editor, paste the contents of `playground-demo.html`.
4. Return to the Visual editor and preview. Check that the video embeds, the
   YouTube fallback link works, and the playground and WiByte links work.
5. Publish the page. Use this excerpt if needed:
   “Watch Vineet Srivastava introduce the Bhash Playground. Try programming in
   Devanagari in your browser and explore his online coding classes at WiByte.”

## Feature it on the homepage

Back up the current homepage content first. Insert the blocks from
`playground-demo-home-feature.html` immediately after the existing Bhash
introduction and its playground/download buttons. Preserve all existing blocks,
navigation, donations, and other projects. Preview on desktop and mobile before
updating the homepage.

Publish the companion page before releasing its incoming links. The English
and Hindi GitHub READMEs and the Playground frontend link to the same permalink.
The Playground feature opens a new tab so the visitor can keep their editor open.

## Verification

- The public companion page returns HTTP 200 and plays the original YouTube video.
- Homepage, both READMEs, and Playground link to the companion page.
- Each surface credits Vineet and links directly to `https://wibyte.in/`.
- The video does not autoplay; the Playground loads no video player or thumbnail.
- Existing homepage content and editor behavior remain available on mobile.

The WordPress files are publication sources; committing them does not publish
or update WordPress. Record the final public page URL and page ID after publication.
