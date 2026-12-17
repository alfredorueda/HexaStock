-- Takes the first level-1 heading as the document title (for the cover) and
-- removes it from the body. Used for the specification, which has no front matter.
function Pandoc(doc)
  for i, block in ipairs(doc.blocks) do
    if block.t == "Header" and block.level == 1 then
      if doc.meta.title == nil then
        doc.meta.title = block.content
      end
      doc.blocks:remove(i)
      break
    end
  end
  return doc
end
