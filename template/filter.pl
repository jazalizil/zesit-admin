#!/usr/bin/perl
# Filtre de contenu du template zesit-admin : lit le fichier source sur
# STDIN, applique les paires (ancien, nouveau[, drapeaux]) passées en ARGV
# (trois arguments par paire, puis « -- ») et écrit le résultat sur STDOUT.
#
# Les paires sont appliquées en deux phases :
#   1. chaque valeur « ancien » est remplacée par une sentinelle
#      \x{1}<numéro>\x{2} — les plus spécifiques d'abord, l'ordre ARGV
#      compte donc (fr.zesit.admin avant zesit, etc.) ;
#   2. chaque sentinelle est expansée en sa valeur « nouveau ».
# La phase 2 garantit qu'une valeur « nouveau » contenant elle-même un
# jeton « ancien » (ex. DOMAIN conservé alors que BRAND change) n'est pas
# re-remplacée : les remplacements ne se mordent pas la queue.
#
# Drapeaux : « i » rend le motif insensible à la casse (hexadécimaux).
use strict;
use warnings;

my @pairs;
while (@ARGV) {
    my $old = shift @ARGV;
    last if $old eq '--';
    die "paire incomplète (ancien sans nouveau)\n" unless @ARGV >= 2;
    my $new  = shift @ARGV;
    my $flag = shift @ARGV;
    push @pairs, [ $old, $new, defined $flag ? $flag : '' ];
}

my $data = do { local $/; <STDIN> };
defined $data or $data = '';

for my $i (0 .. $#pairs) {
    my ( $old, undef, $flag ) = @{ $pairs[$i] };
    next if $old eq '';
    my $pat = qr/\Q$old\E/;
    $pat = qr/(?i:$pat)/ if $flag =~ /i/;
    my $sentinel = "\x{1}" . $i . "\x{2}";
    $data =~ s/$pat/$sentinel/g;
}

for my $i (0 .. $#pairs) {
    my ( undef, $new, undef ) = @{ $pairs[$i] };
    my $sentinel = "\x{1}" . $i . "\x{2}";
    $data =~ s/\Q$sentinel\E/$new/g;
}

print $data;
