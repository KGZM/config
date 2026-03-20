# Bare minimum package template

set -g paur_depends
set -g paur_tags

function stage
    # Install your files here
    # install -D -m 644 "$PAUR_SRCDIR/file" "$PAUR_STAGEDIR/.config/app/file"
end
