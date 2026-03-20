# paur Package Cheatsheet

## Quick Start

```bash
# Copy template
cp _template/minimal.fish mynewpackage/package.fish

# Edit it
$EDITOR mynewpackage/package.fish

# Build and install
paur up mynewpackage
```

## Common Patterns

### Install a single file
```fish
install -D -m 644 "$PAUR_SRCDIR/config.yaml" "$PAUR_STAGEDIR/.config/app/config.yaml"
```

### Install all files from a directory (recursive)
```fish
for file in $PAUR_SRCDIR/dotfiles/**
    if test -f "$file"
        set relpath (string replace "$PAUR_SRCDIR/dotfiles/" "" "$file")
        install -D -m 644 "$file" "$PAUR_STAGEDIR/$relpath"
    end
end
```

### Install executable script
```fish
install -D -m 755 "$PAUR_SRCDIR/script.sh" "$PAUR_STAGEDIR/.local/bin/myscript"
```

### Process template during prepare
```fish
function prepare
    sed "s/{{USER}}/$USER/g" "$PAUR_SRCDIR/template.conf" > "$PAUR_BUILDDIR/app.conf"
end

function stage
    install -D -m 644 "$PAUR_BUILDDIR/app.conf" "$PAUR_STAGEDIR/.config/app/app.conf"
end
```

### Add dependencies
```fish
set -g paur_depends "other/package" "another/package"
```

### Add tags
```fish
set -g paur_tags "dotfiles" "shell"
```

### Check prerequisites
```fish
function prereq
    # Check for required command
    if not command -v docker &>/dev/null
        echo "Error: docker required" >&2
        return 1
    end

    # Check environment variable
    if not set -q DISPLAY
        echo "Error: DISPLAY not set" >&2
        return 1
    end

    # Check file exists
    if not test -f "$PAUR_SRCDIR/required.txt"
        echo "Error: Missing required.txt" >&2
        return 1
    end
end
```

### Restart service after install
```fish
function post_install
    systemctl --user restart myapp.service
end
```

## Environment Variables

| Variable | Available In | Purpose |
|----------|-------------|---------|
| `PAUR_SRCDIR` | All functions | Source package directory |
| `PAUR_BUILDDIR` | prepare(), stage() | Temporary build directory |
| `PAUR_STAGEDIR` | prepare(), stage() | Staging area (becomes $HOME) |
| `PAUR_STAGED_PKG` | Hooks | Staged package copy |
| `PAUR_STAGED_FILES` | Hooks | Staged files |
| `PAUR_DEPLOYED_PKG` | Hooks | Deployed package |
| `PAUR_DEPLOYED_FILES` | Hooks | Deployed files |

## Commands

```bash
paur build <pkg>        # Build package(s) to cache
paur install <pkg>      # Deploy from cache to $HOME
paur up <pkg>           # Build + install
paur up                 # Update all deployed packages
paur down <pkg>         # Uninstall package(s)
paur list               # List deployed packages
paur diff <pkg>         # Show differences from deployment
paur verify <pkg>       # Verify deployed files

# Special syntax
paur build :all         # All packages
paur build :tagname     # All packages with tag
paur build dir/:all     # All packages under dir/
```

## File Permissions

- Regular files: `-m 644`
- Executable scripts: `-m 755`
- Private files (keys, etc.): `-m 600`

## Function Execution Order

1. `prereq()` - Validate all packages (source dir)
2. `prepare()` - Compile/preprocess (build dir)
3. `stage()` - Stage files (staging dir)
4. `pre_install()` - Pre-deployment hook (staged)
5. *Files deployed to $HOME*
6. `post_install()` - Post-deployment hook (deployed)

Uninstall:
1. `pre_uninstall()` - Pre-removal hook (deployed)
2. *Files removed from $HOME*
3. `post_uninstall()` - Post-removal hook (deployed)

## Tips

- Only `stage()` function is required
- Use `install -D` to auto-create parent directories
- Paths in `PAUR_STAGEDIR` are relative to `$HOME`
- Test with `paur build` before `paur up`
- Use `paur diff` to see what changed
- Hooks that fail in `pre_*` stop the operation
- Hooks that fail in `post_*` only warn
