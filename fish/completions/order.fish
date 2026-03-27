function __order_completions
    for dir in ~/.config/orders ~/.config/fish/orders
        for f in $dir/*.fish
            test -f $f || continue
            set -l name (path basename -- $f | string replace '.fish' '')
            set -l desc (string replace -r '^#\s*' '' -- (string match -r '^#.*' -- (head -1 $f)))
            printf "%s\t%s\n" $name $desc
        end
    end
end

complete -c order -f -n 'test (count (commandline -opc)) -le 1' -a '(__order_completions)'
