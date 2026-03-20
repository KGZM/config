return {
  {
    "saghen/blink.cmp",
    opts = {
      keymap = {
        preset = "default",

        -- open / close
        ["<C-Space>"] = { "show", "fallback" },
        ["<C-e>"] = { "hide", "fallback" },

        -- candidate motion
        ["<C-j>"] = { "select_next", "fallback" },
        ["<C-k>"] = { "select_prev", "fallback" },

        -- docs
        ["<C-S-j>"] = { "scroll_documentation_down", "fallback" },
        ["<C-S-k>"] = { "scroll_documentation_up", "fallback" },

        -- accept
        ["<C-l>"] = { "accept", "fallback" },

        -- snippets
        ["<Tab>"] = { "snippet_forward", "fallback" },
        ["<S-Tab>"] = { "snippet_backward", "fallback" },
      },
    },
  },
}
