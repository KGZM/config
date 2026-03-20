function ls --wraps ls --description "Use lsd for common interactive listings, GNU ls for incompatible flags"
    if command -q lsd
        command lsd $argv
    else
        command ls $argv
    end
end
