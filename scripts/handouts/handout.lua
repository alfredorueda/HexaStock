-- Pandoc filter for the CI handouts.
-- * mermaid code blocks become inline SVG pictures (needs the Mermaid CLI, mmdc);
-- * shell code blocks get the "Copy this block" label used by the stylesheet;
-- * the first level-1 heading becomes the document title on the cover;
-- * relative links (CI_SETUP.md) point to the same file on GitHub, so that they
--   still work in the PDF (HANDOUT_REPO_URL, by default the main branch).
local mmdc = os.getenv("MMDC") or "mmdc"
local workdir = os.getenv("HANDOUT_TMP") or "."
local config = (os.getenv("HANDOUT_DIR") or ".") .. "/mermaid.json"
local repo_url = os.getenv("HANDOUT_REPO_URL") or "https://github.com/alfredorueda/HexaStock/blob/main"
local count = 0

-- The handouts sit at the repository root, so a relative link is a path from the root.
function Link(link)
  if not link.target:match("^[%a][%w+.-]*:") and not link.target:match("^#") then
    link.target = repo_url .. "/" .. link.target
  end
  return link
end

local function read_file(path)
  local f = io.open(path, "r")
  if not f then return nil end
  local text = f:read("a")
  f:close()
  return text
end

function CodeBlock(block)
  if block.classes:includes("mermaid") then
    count = count + 1
    local input = string.format("%s/diagram-%d.mmd", workdir, count)
    local output = string.format("%s/diagram-%d.svg", workdir, count)
    local f = assert(io.open(input, "w"))
    f:write(block.text)
    f:close()
    local ok = os.execute(string.format('"%s" --quiet --backgroundColor transparent --configFile "%s" --input "%s" --output "%s"', mmdc, config, input, output))
    local svg = ok and read_file(output)
    if not svg then
      error("mmdc could not render the diagram in " .. input)
    end
    return pandoc.RawBlock("html", '<figure class="diagram">' .. svg .. "</figure>")
  end
  local shell = block.classes:includes("bash") or block.classes:includes("sh")
  block.classes = {}
  if shell then
    block.attributes["label"] = "Copy this block"
  end
  return block
end

function Pandoc(doc)
  local first = doc.blocks[1]
  if first and first.t == "Header" and first.level == 1 then
    doc.meta.title = first.content
    doc.blocks:remove(1)
  end
  return doc
end
