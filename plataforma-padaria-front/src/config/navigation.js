import { ClipboardList, House, Package, ShoppingBag, UserRound, LayoutDashboard, Tags, Clock3, Bell, UsersRound } from "lucide-react";
export const navigationByArea={
  cliente:[{label:"Início",to:"/home",icon:House,end:true},{label:"Meus pedidos",to:"/pedidos",icon:ClipboardList},{label:"Notificações",to:"/notificacoes",icon:Bell},{label:"Meu perfil",to:"/perfil",icon:UserRound}],
  admin:[{label:"Visão geral",to:"/admin",icon:LayoutDashboard,end:true},{label:"Pedidos",to:"/admin/pedidos",icon:ShoppingBag},{label:"Produtos",to:"/admin/produtos",icon:Package},{label:"Categorias",to:"/admin/categorias",icon:Tags},{label:"Estoque",to:"/admin/estoque",icon:ClipboardList},{label:"Turnos de retirada",to:"/admin/retiradas",icon:Clock3},{label:"Notificações",to:"/admin/notificacoes",icon:Bell},{label:"Funcionários",to:"/admin/funcionarios",icon:UsersRound},{label:"Meu perfil",to:"/perfil",icon:UserRound}]
};
